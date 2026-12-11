package com.nhisentinel.remediation.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nhisentinel.approval.entity.Approval;
import com.nhisentinel.approval.repository.ApprovalRepository;
import com.nhisentinel.audit.service.AuditService;
import com.nhisentinel.cloudaccount.entity.CloudAccount;
import com.nhisentinel.cloudaccount.entity.CloudConnection;
import com.nhisentinel.cloudaccount.repository.CloudAccountRepository;
import com.nhisentinel.cloudaccount.repository.CloudConnectionRepository;
import com.nhisentinel.common.api.PageResponse;
import com.nhisentinel.common.exception.ConflictException;
import com.nhisentinel.common.exception.DomainException;
import com.nhisentinel.common.exception.ResourceNotFoundException;
import com.nhisentinel.common.security.TenantContext;
import com.nhisentinel.connector.CloudRemediationExecutor;
import com.nhisentinel.inventory.entity.IdentityType;
import com.nhisentinel.inventory.entity.LifecycleState;
import com.nhisentinel.inventory.entity.NhiIdentity;
import com.nhisentinel.inventory.repository.NhiIdentityRepository;
import com.nhisentinel.lifecycle.service.LifecycleService;
import com.nhisentinel.remediation.dto.*;
import com.nhisentinel.remediation.entity.*;
import com.nhisentinel.remediation.repository.RemediationExecutionRepository;
import com.nhisentinel.remediation.repository.RemediationPlanRepository;
import com.nhisentinel.risk.entity.FindingStatus;
import com.nhisentinel.risk.repository.FindingRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
public class RemediationService {

    private final RemediationPlanRepository planRepository;
    private final ApprovalRepository approvalRepository;
    private final RemediationExecutionRepository executionRepository;
    private final NhiIdentityRepository identityRepository;
    private final CloudAccountRepository accountRepository;
    private final CloudConnectionRepository connectionRepository;
    private final FindingRepository findingRepository;
    private final LifecycleService lifecycleService;
    private final AuditService auditService;
    private final List<CloudRemediationExecutor> executors;
    private final ObjectMapper objectMapper;

    public RemediationService(
            RemediationPlanRepository planRepository,
            ApprovalRepository approvalRepository,
            RemediationExecutionRepository executionRepository,
            NhiIdentityRepository identityRepository,
            CloudAccountRepository accountRepository,
            CloudConnectionRepository connectionRepository,
            FindingRepository findingRepository,
            LifecycleService lifecycleService,
            AuditService auditService,
            List<CloudRemediationExecutor> executors,
            ObjectMapper objectMapper) {
        this.planRepository = planRepository;
        this.approvalRepository = approvalRepository;
        this.executionRepository = executionRepository;
        this.identityRepository = identityRepository;
        this.accountRepository = accountRepository;
        this.connectionRepository = connectionRepository;
        this.findingRepository = findingRepository;
        this.lifecycleService = lifecycleService;
        this.auditService = auditService;
        this.executors = executors;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public RemediationPlanResponse createPlan(CreateRemediationPlanRequest request) {
        TenantContext.PrincipalInfo principal = TenantContext.require();
        UUID orgId = principal.organizationId();

        NhiIdentity identity = identityRepository.findByIdAndOrganizationId(request.identityId(), orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Non-human identity not found"));

        if (identity.getLifecycleState() == LifecycleState.DECOMMISSIONED) {
            throw new ConflictException("Cannot create remediation plan for a DECOMMISSIONED identity");
        }

        // Precondition checks per provider-specific action
        Map<String, Object> params = request.targetParameters() != null ? request.targetParameters() : Map.of();
        if (request.actionType() == RemediationActionType.DEACTIVATE_UNUSED_ACCESS_KEY) {
            if (identity.getIdentityType() != IdentityType.IAM_USER) {
                throw new DomainException(HttpStatus.BAD_REQUEST, "PRECONDITION_FAILED",
                        "DEACTIVATE_UNUSED_ACCESS_KEY applies only to IAM_USER identities");
            }
            Object keyId = params.get("accessKeyId");
            if (keyId == null || String.valueOf(keyId).isBlank()) {
                throw new DomainException(HttpStatus.BAD_REQUEST, "PRECONDITION_FAILED",
                        "targetParameters.accessKeyId is required for DEACTIVATE_UNUSED_ACCESS_KEY");
            }
        }

        OperationalMode mode = request.operationalMode() != null ? request.operationalMode() : OperationalMode.OBSERVE;
        boolean destructive = request.actionType() == RemediationActionType.DECOMMISSION_IDENTITY
                || request.actionType() == RemediationActionType.DEACTIVATE_UNUSED_ACCESS_KEY;

        String planHash = computePlanHash(request.actionType(), identity.getId(), params);

        RemediationPlan plan = new RemediationPlan();
        plan.setOrganizationId(orgId);
        plan.setIdentityId(identity.getId());
        plan.setFindingId(request.findingId());
        plan.setActionType(request.actionType());
        plan.setOperationalMode(mode);
        plan.setTitle(request.title().trim());
        plan.setRationale(request.rationale().trim());
        plan.setTargetParameters(params);
        plan.setPlanHash(planHash);
        plan.setSnapshotObservedAt(identity.getLastObservedAt());
        plan.setApprovalRequired(true);
        plan.setDestructiveAction(destructive);
        plan.setProposedByUserId(principal.userId());
        plan.setProposedByEmail(principal.email());
        plan.setExpiresAt(Instant.now().plus(7, ChronoUnit.DAYS));
        plan.setStatus(mode == OperationalMode.OBSERVE || mode == OperationalMode.RECOMMEND
                ? RemediationPlanStatus.PROPOSED
                : RemediationPlanStatus.PENDING_APPROVAL);

        plan = planRepository.save(plan);
        lifecycleService.transitionState(
                identity,
                LifecycleState.REMEDIATION_PENDING,
                "Remediation plan created: " + plan.getActionType(),
                Map.of("remediationPlanId", plan.getId().toString())
        );

        auditService.recordCurrentActor(
                "REMEDIATION_PLAN_CREATED",
                "REMEDIATION_PLAN",
                plan.getId().toString(),
                "SUCCESS",
                Map.of("actionType", plan.getActionType().name(), "mode", mode.name(), "planHash", planHash)
        );

        return toResponse(plan);
    }

    @Transactional(readOnly = true)
    public PageResponse<RemediationPlanResponse> listPlans(RemediationPlanStatus status, int page, int size) {
        UUID orgId = TenantContext.requireOrganizationId();
        int clampedSize = Math.min(Math.max(size, 1), 100);
        var pageable = PageRequest.of(Math.max(page, 0), clampedSize);
        var result = status != null
                ? planRepository.findByOrganizationIdAndStatusOrderByCreatedAtDesc(orgId, status, pageable)
                : planRepository.findByOrganizationIdOrderByCreatedAtDesc(orgId, pageable);
        return PageResponse.from(result.map(this::toResponse));
    }

    @Transactional(readOnly = true)
    public RemediationPlanResponse getPlan(UUID planId) {
        UUID orgId = TenantContext.requireOrganizationId();
        RemediationPlan plan = planRepository.findByIdAndOrganizationId(planId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Remediation plan not found"));
        return toResponse(plan);
    }

    @Transactional
    public RemediationPlanResponse approvePlan(UUID planId, ApprovalDecisionRequest request) {
        TenantContext.PrincipalInfo principal = TenantContext.require();
        UUID orgId = principal.organizationId();

        RemediationPlan plan = planRepository.findByIdAndOrganizationId(planId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Remediation plan not found"));

        if (plan.getStatus() == RemediationPlanStatus.EXECUTED || plan.getStatus() == RemediationPlanStatus.REJECTED) {
            throw new ConflictException("Cannot approve a plan in status " + plan.getStatus());
        }

        NhiIdentity identity = identityRepository.findByIdAndOrganizationId(plan.getIdentityId(), orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Target identity not found"));

        if (isPlanStale(plan, identity)) {
            plan.setStatus(RemediationPlanStatus.STALE);
            planRepository.save(plan);
            throw new DomainException(HttpStatus.CONFLICT, "STALE_REMEDIATION_PLAN",
                    "Remediation plan is stale because the identity changed or the plan expired");
        }

        Approval approval = new Approval();
        approval.setOrganizationId(orgId);
        approval.setRemediationPlanId(plan.getId());
        approval.setDecision("APPROVED");
        approval.setBoundActionType(plan.getActionType().name());
        approval.setBoundTargetIdentityId(plan.getIdentityId());
        approval.setBoundPlanHash(plan.getPlanHash());
        approval.setApproverUserId(principal.userId());
        approval.setApproverEmail(principal.email());
        approval.setComments(request != null ? request.comments() : null);
        approvalRepository.save(approval);

        plan.setStatus(RemediationPlanStatus.APPROVED);
        if (plan.getOperationalMode() == OperationalMode.OBSERVE || plan.getOperationalMode() == OperationalMode.RECOMMEND) {
            plan.setOperationalMode(OperationalMode.APPROVE);
        }
        plan = planRepository.save(plan);

        auditService.recordCurrentActor(
                "REMEDIATION_PLAN_APPROVED",
                "REMEDIATION_PLAN",
                plan.getId().toString(),
                "SUCCESS",
                Map.of("boundPlanHash", plan.getPlanHash(), "actionType", plan.getActionType().name())
        );

        return toResponse(plan);
    }

    @Transactional
    public RemediationPlanResponse rejectPlan(UUID planId, ApprovalDecisionRequest request) {
        TenantContext.PrincipalInfo principal = TenantContext.require();
        UUID orgId = principal.organizationId();

        RemediationPlan plan = planRepository.findByIdAndOrganizationId(planId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Remediation plan not found"));

        if (plan.getStatus() == RemediationPlanStatus.EXECUTED) {
            throw new ConflictException("Cannot reject an already executed remediation plan");
        }

        Approval approval = new Approval();
        approval.setOrganizationId(orgId);
        approval.setRemediationPlanId(plan.getId());
        approval.setDecision("REJECTED");
        approval.setBoundActionType(plan.getActionType().name());
        approval.setBoundTargetIdentityId(plan.getIdentityId());
        approval.setBoundPlanHash(plan.getPlanHash());
        approval.setApproverUserId(principal.userId());
        approval.setApproverEmail(principal.email());
        approval.setComments(request != null ? request.comments() : null);
        approvalRepository.save(approval);

        plan.setStatus(RemediationPlanStatus.REJECTED);
        plan = planRepository.save(plan);

        auditService.recordCurrentActor(
                "REMEDIATION_PLAN_REJECTED",
                "REMEDIATION_PLAN",
                plan.getId().toString(),
                "SUCCESS",
                Map.of("actionType", plan.getActionType().name())
        );

        return toResponse(plan);
    }

    @Transactional
    public RemediationExecutionResponse executePlan(UUID planId, ExecuteRemediationRequest request) {
        TenantContext.PrincipalInfo principal = TenantContext.require();
        UUID orgId = principal.organizationId();

        String idempotencyKey = (request != null && request.idempotencyKey() != null && !request.idempotencyKey().isBlank())
                ? request.idempotencyKey().trim()
                : "exec-" + planId;

        var existingExec = executionRepository.findByIdempotencyKey(idempotencyKey);
        if (existingExec.isPresent()) {
            return RemediationExecutionResponse.from(existingExec.get());
        }

        RemediationPlan plan = planRepository.findByIdAndOrganizationId(planId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Remediation plan not found"));

        if (plan.getOperationalMode() == OperationalMode.OBSERVE) {
            throw new DomainException(HttpStatus.CONFLICT, "OBSERVE_MODE_RESTRICTION",
                    "Cannot execute remediation while plan is in OBSERVE mode");
        }

        if (plan.getStatus() != RemediationPlanStatus.APPROVED) {
            throw new DomainException(HttpStatus.CONFLICT, "APPROVAL_REQUIRED",
                    "Remediation plan must be APPROVED before execution (current status: " + plan.getStatus() + ")");
        }

        NhiIdentity identity = identityRepository.findByIdAndOrganizationId(plan.getIdentityId(), orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Target identity not found"));

        if (isPlanStale(plan, identity)) {
            plan.setStatus(RemediationPlanStatus.STALE);
            planRepository.save(plan);
            throw new DomainException(HttpStatus.CONFLICT, "STALE_REMEDIATION_PLAN",
                    "Stale remediation plan rejected: identity state changed or plan expired after approval");
        }

        // Verify approval binding to exact action and target hash
        Approval approval = approvalRepository
                .findFirstByOrganizationIdAndRemediationPlanIdAndDecisionOrderByDecidedAtDesc(orgId, planId, "APPROVED")
                .orElseThrow(() -> new DomainException(HttpStatus.CONFLICT, "APPROVAL_BINDING_MISSING",
                        "No valid approval record bound to this remediation plan"));

        if (!plan.getPlanHash().equals(approval.getBoundPlanHash())
                || !plan.getIdentityId().equals(approval.getBoundTargetIdentityId())) {
            throw new DomainException(HttpStatus.CONFLICT, "APPROVAL_BINDING_MISMATCH",
                    "Approval binding does not match current plan hash or target identity");
        }

        if (plan.getActionType() == RemediationActionType.DECOMMISSION_IDENTITY
                && (request == null || !Boolean.TRUE.equals(request.confirmDecommission()))) {
            throw new DomainException(HttpStatus.BAD_REQUEST, "DESTRUCTIVE_VERIFICATION_REQUIRED",
                    "Decommissioning requires explicit confirmDecommission=true verification");
        }

        CloudAccount account = accountRepository.findByIdAndOrganizationId(identity.getCloudAccountId(), orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Cloud account not found"));
        CloudConnection conn = connectionRepository.findByCloudAccountIdAndOrganizationId(account.getId(), orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Cloud connection not found"));

        CloudRemediationExecutor executor = executors.stream()
                .filter(e -> e.provider() == identity.getProvider())
                .findFirst()
                .orElseThrow(() -> new DomainException(HttpStatus.BAD_REQUEST, "UNSUPPORTED_PROVIDER",
                        "No remediation executor registered for " + identity.getProvider()));

        var outcome = executor.execute(new CloudRemediationExecutor.ExecutionContext(
                identity.getProvider(),
                account.getAccountIdentifier(),
                conn.getRoleArn(),
                conn.getExternalId(),
                conn.getRegion(),
                identity.getNativeIdentityId(),
                identity.getDisplayName(),
                plan.getActionType(),
                plan.getTargetParameters()
        ));

        RemediationExecution execution = new RemediationExecution();
        execution.setOrganizationId(orgId);
        execution.setRemediationPlanId(plan.getId());
        execution.setIdempotencyKey(idempotencyKey);
        execution.setStatus(outcome.success() ? "SUCCEEDED" : "FAILED");
        execution.setVerificationStatus(outcome.verificationStatus());
        execution.setVerificationDetails(outcome.verificationDetails());
        execution.setExecutionLogs(outcome.logs());
        execution.setErrorMessage(outcome.errorMessage());
        execution.setExecutedByUserId(principal.userId());
        execution.setExecutedByEmail(principal.email());
        execution = executionRepository.save(execution);

        if (outcome.success()) {
            plan.setStatus(RemediationPlanStatus.EXECUTED);
            LifecycleState targetLifecycle = plan.getActionType() == RemediationActionType.DECOMMISSION_IDENTITY
                    ? LifecycleState.DECOMMISSIONED
                    : LifecycleState.REMEDIATED;
            lifecycleService.transitionState(
                    identity,
                    targetLifecycle,
                    "Remediation executed: " + plan.getActionType(),
                    Map.of("remediationPlanId", plan.getId().toString(), "executionId", execution.getId().toString())
            );
            if (plan.getFindingId() != null) {
                findingRepository.findByIdAndOrganizationId(plan.getFindingId(), orgId).ifPresent(f -> {
                    f.setStatus(FindingStatus.RESOLVED);
                    f.setResolvedAt(Instant.now());
                    findingRepository.save(f);
                });
            }
        } else {
            plan.setStatus(RemediationPlanStatus.FAILED);
        }
        planRepository.save(plan);

        auditService.recordCurrentActor(
                "REMEDIATION_EXECUTED",
                "REMEDIATION_PLAN",
                plan.getId().toString(),
                outcome.success() ? "SUCCESS" : "FAILURE",
                Map.of(
                        "actionType", plan.getActionType().name(),
                        "verificationStatus", outcome.verificationStatus(),
                        "executionId", execution.getId().toString()
                )
        );

        return RemediationExecutionResponse.from(execution);
    }

    private boolean isPlanStale(RemediationPlan plan, NhiIdentity identity) {
        if (Instant.now().isAfter(plan.getExpiresAt())) {
            return true;
        }
        if (identity.getLastObservedAt() != null && plan.getSnapshotObservedAt() != null
                && identity.getLastObservedAt().isAfter(plan.getSnapshotObservedAt())) {
            return true;
        }
        String currentHash = computePlanHash(plan.getActionType(), plan.getIdentityId(), plan.getTargetParameters());
        return !currentHash.equals(plan.getPlanHash());
    }

    private String computePlanHash(RemediationActionType actionType, UUID identityId, Map<String, Object> params) {
        try {
            String canonical = actionType.name() + ":" + identityId + ":" + objectMapper.writeValueAsString(
                    new TreeMap<>(params != null ? params : Map.of())
            );
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(canonical.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to compute remediation plan hash", ex);
        }
    }

    private RemediationPlanResponse toResponse(RemediationPlan plan) {
        UUID orgId = plan.getOrganizationId();
        var approvals = approvalRepository
                .findByOrganizationIdAndRemediationPlanIdOrderByDecidedAtDesc(orgId, plan.getId())
                .stream().map(ApprovalResponse::from).toList();
        var executions = executionRepository
                .findByOrganizationIdAndRemediationPlanIdOrderByExecutedAtDesc(orgId, plan.getId())
                .stream().map(RemediationExecutionResponse::from).toList();
        return RemediationPlanResponse.from(plan, approvals, executions);
    }
}

