package com.nhisentinel.lifecycle.service;

import com.nhisentinel.activity.entity.ActivityRecord;
import com.nhisentinel.audit.service.AuditService;
import com.nhisentinel.cloudaccount.entity.EnvironmentType;
import com.nhisentinel.common.api.PageResponse;
import com.nhisentinel.common.exception.DomainException;
import com.nhisentinel.common.exception.ResourceNotFoundException;
import com.nhisentinel.common.security.TenantContext;
import com.nhisentinel.credential.entity.CredentialMetadata;
import com.nhisentinel.inventory.entity.LifecycleState;
import com.nhisentinel.inventory.entity.NhiIdentity;
import com.nhisentinel.inventory.repository.NhiIdentityRepository;
import com.nhisentinel.lifecycle.dto.PeriodicReviewRequest;
import com.nhisentinel.lifecycle.entity.LifecycleEvent;
import com.nhisentinel.lifecycle.repository.LifecycleEventRepository;
import com.nhisentinel.permission.entity.IdentityPermission;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class LifecycleService {

    private static final int REVIEW_CADENCE_DAYS = 90;

    private final LifecycleEventRepository eventRepository;
    private final NhiIdentityRepository identityRepository;
    private final AuditService auditService;

    public LifecycleService(
            LifecycleEventRepository eventRepository,
            NhiIdentityRepository identityRepository,
            AuditService auditService) {
        this.eventRepository = eventRepository;
        this.identityRepository = identityRepository;
        this.auditService = auditService;
    }

    @Transactional
    public LifecycleEvent transitionState(NhiIdentity identity, LifecycleState targetState, String reason,
                                          Map<String, Object> metadata) {
        LifecycleState current = identity.getLifecycleState();
        if (current == LifecycleState.DECOMMISSIONED && targetState != LifecycleState.DECOMMISSIONED) {
            throw new DomainException(HttpStatus.CONFLICT, "IDENTITY_DECOMMISSIONED",
                    "Decommissioned identities preserve historical records and cannot be reactivated");
        }
        if (current == targetState) {
            return null;
        }

        TenantContext.PrincipalInfo principal = TenantContext.get();
        LifecycleEvent event = new LifecycleEvent();
        event.setOrganizationId(identity.getOrganizationId());
        event.setIdentityId(identity.getId());
        event.setFromState(current);
        event.setToState(targetState);
        event.setTriggerReason(reason);
        if (principal != null) {
            event.setActorUserId(principal.userId());
            event.setActorEmail(principal.email());
        }
        event.setMetadata(metadata != null ? metadata : Map.of());
        event = eventRepository.save(event);

        identity.setLifecycleState(targetState);
        identityRepository.save(identity);
        return event;
    }

    @Transactional
    public void evaluateAutomatedTriggers(
            NhiIdentity identity,
            boolean hasVerifiedOwner,
            List<IdentityPermission> permissions,
            List<CredentialMetadata> credentials,
            ActivityRecord latestActivity) {
        if (identity.getLifecycleState() == LifecycleState.DECOMMISSIONED
                || identity.getLifecycleState() == LifecycleState.REMEDIATION_PENDING) {
            return;
        }

        Instant now = Instant.now();
        if (identity.getNextReviewDueAt() == null) {
            identity.setNextReviewDueAt(now.plus(REVIEW_CADENCE_DAYS, ChronoUnit.DAYS));
            identityRepository.save(identity);
        }

        boolean missingProdOwner = !hasVerifiedOwner && identity.getEnvironment() == EnvironmentType.PRODUCTION;
        boolean nonCompliantCred = credentials.stream().anyMatch(c -> !c.isRotationCompliant());
        boolean highRiskPerm = permissions.stream().anyMatch(p -> p.isAdministrative() || p.isBroadTrustPolicy());
        boolean inactive = latestActivity != null && latestActivity.isInactivityCandidate();
        boolean reviewOverdue = identity.getNextReviewDueAt().isBefore(now);

        if (missingProdOwner || nonCompliantCred || highRiskPerm || inactive || reviewOverdue) {
            String reason = missingProdOwner ? "Missing verified owner in PRODUCTION"
                    : nonCompliantCred ? "Credential rotation policy overdue"
                    : highRiskPerm ? "Sensitive administrative or broad trust permissions detected"
                    : inactive ? "Inactivity threshold exceeded"
                    : "Periodic lifecycle review overdue";
            transitionState(identity, LifecycleState.REVIEW_REQUIRED, reason, Map.of("automated", true));
        } else if (hasVerifiedOwner && (identity.getLifecycleState() == LifecycleState.DISCOVERED
                || identity.getLifecycleState() == LifecycleState.CLASSIFIED)) {
            transitionState(identity, LifecycleState.ACTIVE, "Verified owner and compliant posture", Map.of("automated", true));
        }
    }

    @Transactional
    public LifecycleEvent completePeriodicReview(UUID identityId, PeriodicReviewRequest request) {
        UUID orgId = TenantContext.requireOrganizationId();
        NhiIdentity identity = identityRepository.findByIdAndOrganizationId(identityId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Non-human identity not found"));

        Instant now = Instant.now();
        identity.setLastReviewedAt(now);
        identity.setNextReviewDueAt(now.plus(REVIEW_CADENCE_DAYS, ChronoUnit.DAYS));

        LifecycleState target = switch (request.decision()) {
            case "APPROVE_ACTIVE" -> LifecycleState.ACTIVE;
            case "REQUIRE_REMEDIATION" -> LifecycleState.REMEDIATION_PENDING;
            case "REQUEST_DECOMMISSION" -> LifecycleState.REVIEW_REQUIRED;
            default -> throw new IllegalArgumentException("Unsupported decision");
        };

        String reason = "Periodic review completed: " + request.decision()
                + (request.notes() != null && !request.notes().isBlank() ? " — " + request.notes() : "");
        LifecycleEvent event = transitionState(
                identity,
                target,
                reason,
                Map.of("decision", request.decision(), "notes", request.notes() != null ? request.notes() : "")
        );

        if (event == null) {
            // Record review event even if state stayed the same
            TenantContext.PrincipalInfo principal = TenantContext.require();
            event = new LifecycleEvent();
            event.setOrganizationId(orgId);
            event.setIdentityId(identityId);
            event.setFromState(identity.getLifecycleState());
            event.setToState(target);
            event.setTriggerReason(reason);
            event.setActorUserId(principal.userId());
            event.setActorEmail(principal.email());
            event.setMetadata(Map.of("decision", request.decision()));
            event = eventRepository.save(event);
            identityRepository.save(identity);
        }

        auditService.recordCurrentActor(
                "IDENTITY_PERIODIC_REVIEW",
                "NHI_IDENTITY",
                identityId.toString(),
                "SUCCESS",
                Map.of("decision", request.decision(), "resultingState", target.name())
        );

        return event;
    }

    @Transactional(readOnly = true)
    public PageResponse<LifecycleEvent> listEvents(int page, int size) {
        UUID orgId = TenantContext.requireOrganizationId();
        int clampedSize = Math.min(Math.max(size, 1), 100);
        return PageResponse.from(
                eventRepository.findByOrganizationIdOrderByCreatedAtDesc(
                        orgId, PageRequest.of(Math.max(page, 0), clampedSize)
                )
        );
    }

    @Transactional(readOnly = true)
    public List<LifecycleEvent> getEventsForIdentity(UUID identityId) {
        UUID orgId = TenantContext.requireOrganizationId();
        return eventRepository.findByOrganizationIdAndIdentityIdOrderByCreatedAtDesc(orgId, identityId);
    }
}

