package com.nhisentinel.risk.service;

import com.nhisentinel.activity.entity.ActivityRecord;
import com.nhisentinel.audit.service.AuditService;
import com.nhisentinel.cloudaccount.entity.EnvironmentType;
import com.nhisentinel.common.api.PageResponse;
import com.nhisentinel.common.exception.ResourceNotFoundException;
import com.nhisentinel.common.security.TenantContext;
import com.nhisentinel.credential.entity.CredentialMetadata;
import com.nhisentinel.inventory.entity.NhiIdentity;
import com.nhisentinel.inventory.entity.RiskSeverity;
import com.nhisentinel.permission.entity.IdentityPermission;
import com.nhisentinel.risk.entity.Finding;
import com.nhisentinel.risk.entity.FindingStatus;
import com.nhisentinel.risk.entity.RiskAssessment;
import com.nhisentinel.risk.repository.FindingRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;

@Service
public class FindingService {

    private final FindingRepository findingRepository;
    private final AuditService auditService;

    public FindingService(FindingRepository findingRepository, AuditService auditService) {
        this.findingRepository = findingRepository;
        this.auditService = auditService;
    }

    @Transactional
    public void syncFindingsForIdentity(
            NhiIdentity identity,
            RiskAssessment assessment,
            List<IdentityPermission> permissions,
            List<CredentialMetadata> credentials,
            ActivityRecord latestActivity,
            boolean hasVerifiedOwner) {

        UUID orgId = identity.getOrganizationId();
        UUID identityId = identity.getId();
        Map<String, FindingCandidate> candidates = new LinkedHashMap<>();

        // 1. Ownership findings
        if (!hasVerifiedOwner) {
            boolean isProd = identity.getEnvironment() == EnvironmentType.PRODUCTION;
            candidates.put(
                    isProd ? "UNOWNED_PRODUCTION_IDENTITY" : "UNOWNED_IDENTITY",
                    new FindingCandidate(
                            isProd ? "Unowned Production Non-Human Identity" : "Unowned Non-Human Identity",
                            "Identity '" + identity.getDisplayName() + "' has no verified administrative owner.",
                            isProd ? RiskSeverity.HIGH : RiskSeverity.MEDIUM,
                            new BigDecimal("95.00"),
                            "Assign a verified owner via Identity Details governance controls.",
                            Map.of("environment", identity.getEnvironment().name(), "hasVerifiedOwner", false)
                    )
            );
        }

        // 2. Permission findings
        permissions.stream().filter(IdentityPermission::isAdministrative).findFirst().ifPresent(p ->
                candidates.put("ADMIN_PRIVILEGE", new FindingCandidate(
                        "Administrative Privilege Granted",
                        "Policy '" + p.getPolicyName() + "' grants full administrative privileges.",
                        identity.getEnvironment() == EnvironmentType.PRODUCTION ? RiskSeverity.CRITICAL : RiskSeverity.HIGH,
                        new BigDecimal("95.00"),
                        "Scope down permissions to least-privilege actions required by the workload.",
                        Map.of("policyName", p.getPolicyName(), "policyType", p.getPolicyType())
                ))
        );

        permissions.stream().filter(IdentityPermission::isBroadTrustPolicy).findFirst().ifPresent(p ->
                candidates.put("BROAD_TRUST_POLICY", new FindingCandidate(
                        "Broad or Unconditioned Role Trust Policy",
                        "Trust policy allows wildcard or unconditioned external principals.",
                        p.getExternalPrincipals().contains("*") ? RiskSeverity.CRITICAL : RiskSeverity.HIGH,
                        new BigDecimal("90.00"),
                        "Restrict AssumeRole trust policy principals and require ExternalId or condition keys.",
                        Map.of("externalPrincipals", p.getExternalPrincipals())
                ))
        );

        permissions.stream().filter(p -> !p.isAdministrative() && (p.isHasWildcardAction() || p.isHasWildcardResource())).findFirst().ifPresent(p ->
                candidates.put("WILDCARD_PERMISSIONS", new FindingCandidate(
                        "Excessive Wildcard Permissions",
                        "Policy '" + p.getPolicyName() + "' contains wildcard actions or resources.",
                        RiskSeverity.HIGH,
                        new BigDecimal("85.00"),
                        "Replace wildcard actions/resources with explicit ARNs and action lists.",
                        Map.of("policyName", p.getPolicyName())
                ))
        );

        // 3. Credential findings
        credentials.stream().filter(c -> !c.isRotationCompliant()).findFirst().ifPresent(c ->
                candidates.put("STALE_ACCESS_KEY", new FindingCandidate(
                        "Long-Lived Access Key Exceeding Rotation Policy",
                        "Active access key " + c.getCredentialIdentifier() + " is " + c.getAgeDays() + " days old (threshold: 90d).",
                        c.getAgeDays() > 180 ? RiskSeverity.CRITICAL : RiskSeverity.HIGH,
                        new BigDecimal("98.00"),
                        "Rotate the access key or migrate the workload to short-lived IAM role credentials.",
                        Map.of("credentialIdentifier", c.getCredentialIdentifier(), "ageDays", c.getAgeDays())
                ))
        );

        credentials.stream().filter(c -> c.getAnomalies().contains("ACTIVE_KEY_NEVER_USED")).findFirst().ifPresent(c ->
                candidates.put("UNUSED_ACTIVE_KEY", new FindingCandidate(
                        "Active Access Key Never Used",
                        "Access key " + c.getCredentialIdentifier() + " is active but has no recorded usage.",
                        RiskSeverity.MEDIUM,
                        new BigDecimal("85.00"),
                        "Verify if the key is needed and deactivate if unused.",
                        Map.of("credentialIdentifier", c.getCredentialIdentifier())
                ))
        );

        // 4. Activity findings (only when telemetry is available; missing telemetry is NOT inactivity)
        if (latestActivity != null && latestActivity.isTelemetryAvailable() && latestActivity.isInactivityCandidate()) {
            candidates.put("INACTIVE_IDENTITY_CANDIDATE", new FindingCandidate(
                    "Inactive Non-Human Identity Candidate",
                    "No activity observed for " + latestActivity.getDaysSinceLastActivity() + " days.",
                    RiskSeverity.MEDIUM,
                    new BigDecimal("80.00"),
                    "Initiate periodic lifecycle review with the owner before decommissioning.",
                    Map.of("daysSinceLastActivity", latestActivity.getDaysSinceLastActivity())
            ));
        }

        // 5. Missing from last complete scan
        if (!identity.isPresentInLastScan()) {
            candidates.put("ORPHANED_MISSING_FROM_SCAN", new FindingCandidate(
                    "Identity Missing From Latest Complete Scan",
                    "Identity '" + identity.getDisplayName() + "' was not observed in the latest complete discovery scan.",
                    RiskSeverity.HIGH,
                    new BigDecimal("90.00"),
                    "Confirm whether this identity was deleted in the cloud provider and decommission its record.",
                    Map.of("lastObservedAt", identity.getLastObservedAt().toString())
            ));
        }

        Instant now = Instant.now();

        // Upsert active candidates (preventing duplicates)
        for (var entry : candidates.entrySet()) {
            String key = entry.getKey();
            FindingCandidate c = entry.getValue();

            Finding finding = findingRepository
                    .findByOrganizationIdAndIdentityIdAndFindingKey(orgId, identityId, key)
                    .orElseGet(Finding::new);

            boolean isNew = finding.getId() == null;
            finding.setOrganizationId(orgId);
            finding.setIdentityId(identityId);
            finding.setRiskAssessmentId(assessment.getId());
            finding.setFindingKey(key);
            finding.setTitle(c.title());
            finding.setDescription(c.description());
            finding.setSeverity(c.severity());
            finding.setConfidenceScore(c.confidence());
            finding.setRecommendedAction(c.recommendedAction());
            finding.setEvidence(c.evidence());
            finding.setLastDetectedAt(now);

            if (isNew || finding.getStatus() == FindingStatus.RESOLVED) {
                finding.setStatus(FindingStatus.OPEN);
                finding.setResolvedAt(null);
            }
            findingRepository.save(finding);
        }

        // Resolve previously OPEN findings whose condition no longer holds
        List<Finding> existing = findingRepository.findByOrganizationIdAndIdentityIdOrderByLastDetectedAtDesc(orgId, identityId);
        for (Finding f : existing) {
            if (f.getStatus() == FindingStatus.OPEN && !candidates.containsKey(f.getFindingKey())) {
                f.setStatus(FindingStatus.RESOLVED);
                f.setResolvedAt(now);
                findingRepository.save(f);
            }
        }
    }

    @Transactional(readOnly = true)
    public PageResponse<Finding> listFindings(RiskSeverity severity, FindingStatus status, String search, int page, int size) {
        UUID orgId = TenantContext.requireOrganizationId();

        Specification<Finding> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("organizationId"), orgId));
            if (severity != null) predicates.add(cb.equal(root.get("severity"), severity));
            if (status != null) predicates.add(cb.equal(root.get("status"), status));
            if (search != null && !search.isBlank()) {
                String pattern = "%" + search.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("title")), pattern),
                        cb.like(cb.lower(root.get("findingKey")), pattern),
                        cb.like(cb.lower(root.get("description")), pattern)
                ));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };

        int clampedSize = Math.min(Math.max(size, 1), 100);
        return PageResponse.from(
                findingRepository.findAll(spec, PageRequest.of(Math.max(page, 0), clampedSize, Sort.by(Sort.Direction.DESC, "lastDetectedAt")))
        );
    }

    @Transactional(readOnly = true)
    public Finding getFinding(UUID findingId) {
        UUID orgId = TenantContext.requireOrganizationId();
        return findingRepository.findByIdAndOrganizationId(findingId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Finding not found"));
    }

    @Transactional(readOnly = true)
    public List<Finding> getFindingsForIdentity(UUID identityId) {
        UUID orgId = TenantContext.requireOrganizationId();
        return findingRepository.findByOrganizationIdAndIdentityIdOrderByLastDetectedAtDesc(orgId, identityId);
    }

    @Transactional
    public Finding updateStatus(UUID findingId, FindingStatus status) {
        UUID orgId = TenantContext.requireOrganizationId();
        Finding finding = findingRepository.findByIdAndOrganizationId(findingId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Finding not found"));

        finding.setStatus(status);
        finding.setResolvedAt(status == FindingStatus.RESOLVED ? Instant.now() : null);
        finding = findingRepository.save(finding);

        auditService.recordCurrentActor(
                "FINDING_STATUS_UPDATED",
                "FINDING",
                findingId.toString(),
                "SUCCESS",
                Map.of("findingKey", finding.getFindingKey(), "newStatus", status.name())
        );

        return finding;
    }

    private record FindingCandidate(
            String title,
            String description,
            RiskSeverity severity,
            BigDecimal confidence,
            String recommendedAction,
            Map<String, Object> evidence
    ) {}
}

