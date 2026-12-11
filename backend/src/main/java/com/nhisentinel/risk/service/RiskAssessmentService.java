package com.nhisentinel.risk.service;

import com.nhisentinel.activity.entity.ActivityRecord;
import com.nhisentinel.activity.repository.ActivityRecordRepository;
import com.nhisentinel.audit.service.AuditService;
import com.nhisentinel.cloudaccount.entity.EnvironmentType;
import com.nhisentinel.common.api.PageResponse;
import com.nhisentinel.common.exception.ResourceNotFoundException;
import com.nhisentinel.common.security.TenantContext;
import com.nhisentinel.credential.entity.CredentialMetadata;
import com.nhisentinel.credential.repository.CredentialMetadataRepository;
import com.nhisentinel.inventory.entity.LifecycleState;
import com.nhisentinel.inventory.entity.NhiIdentity;
import com.nhisentinel.inventory.entity.RiskSeverity;
import com.nhisentinel.inventory.repository.NhiIdentityRepository;
import com.nhisentinel.lifecycle.service.LifecycleService;
import com.nhisentinel.ownership.service.OwnershipResolutionService;
import com.nhisentinel.permission.entity.IdentityPermission;
import com.nhisentinel.permission.repository.IdentityPermissionRepository;
import com.nhisentinel.risk.entity.RiskAssessment;
import com.nhisentinel.risk.repository.RiskAssessmentRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.util.*;

@Service
public class RiskAssessmentService {

    public static final String CALCULATION_VERSION = "v1.0.0";

    private final NhiIdentityRepository identityRepository;
    private final IdentityPermissionRepository permissionRepository;
    private final CredentialMetadataRepository credentialRepository;
    private final ActivityRecordRepository activityRepository;
    private final OwnershipResolutionService ownershipService;
    private final RiskAssessmentRepository riskRepository;
    private final FindingService findingService;
    private final LifecycleService lifecycleService;
    private final AuditService auditService;

    public RiskAssessmentService(
            NhiIdentityRepository identityRepository,
            IdentityPermissionRepository permissionRepository,
            CredentialMetadataRepository credentialRepository,
            ActivityRecordRepository activityRepository,
            OwnershipResolutionService ownershipService,
            RiskAssessmentRepository riskRepository,
            FindingService findingService,
            LifecycleService lifecycleService,
            AuditService auditService) {
        this.identityRepository = identityRepository;
        this.permissionRepository = permissionRepository;
        this.credentialRepository = credentialRepository;
        this.activityRepository = activityRepository;
        this.ownershipService = ownershipService;
        this.riskRepository = riskRepository;
        this.findingService = findingService;
        this.lifecycleService = lifecycleService;
        this.auditService = auditService;
    }

    @Transactional
    public List<RiskAssessment> assessOrganization(UUID optionalIdentityId) {
        UUID orgId = TenantContext.requireOrganizationId();
        List<NhiIdentity> targets;
        if (optionalIdentityId != null) {
            NhiIdentity single = identityRepository.findByIdAndOrganizationId(optionalIdentityId, orgId)
                    .orElseThrow(() -> new ResourceNotFoundException("Non-human identity not found"));
            targets = List.of(single);
        } else {
            targets = identityRepository.findAll((root, query, cb) -> cb.equal(root.get("organizationId"), orgId));
        }

        List<RiskAssessment> assessments = new ArrayList<>();
        for (NhiIdentity identity : targets) {
            assessments.add(assessIdentityInternal(identity));
        }

        auditService.recordCurrentActor(
                "RISK_ASSESSMENT_EXECUTED",
                "ORGANIZATION",
                orgId.toString(),
                "SUCCESS",
                Map.of("assessedCount", assessments.size(), "version", CALCULATION_VERSION)
        );
        return assessments;
    }

    @Transactional
    public RiskAssessment assessIdentityInternal(NhiIdentity identity) {
        UUID orgId = identity.getOrganizationId();
        UUID identityId = identity.getId();

        List<IdentityPermission> permissions = permissionRepository.findByOrganizationIdAndIdentityId(orgId, identityId);
        List<CredentialMetadata> credentials = credentialRepository.findByOrganizationIdAndIdentityId(orgId, identityId);
        List<ActivityRecord> activities = activityRepository.findByOrganizationIdAndIdentityIdOrderByAnalyzedAtDesc(orgId, identityId);
        boolean hasVerifiedOwner = ownershipService.hasVerifiedOwner(orgId, identityId);

        List<String> triggeredRules = new ArrayList<>();

        // 1. Permission Risk (30%)
        double permScore = 0;
        boolean hasAdmin = permissions.stream().anyMatch(IdentityPermission::isAdministrative);
        boolean hasWildcardAction = permissions.stream().anyMatch(IdentityPermission::isHasWildcardAction);
        boolean hasWildcardRes = permissions.stream().anyMatch(IdentityPermission::isHasWildcardResource);
        boolean hasIamMod = permissions.stream().anyMatch(IdentityPermission::isHasIamModification);
        boolean hasBroadTrust = permissions.stream().anyMatch(IdentityPermission::isBroadTrustPolicy);
        boolean hasWildcardPrincipal = permissions.stream().anyMatch(p -> p.getExternalPrincipals().contains("*"));

        if (hasAdmin) { permScore += 85; triggeredRules.add("PERM_ADMIN_POLICY"); }
        if (hasBroadTrust) { permScore += 80; triggeredRules.add("PERM_BROAD_TRUST_POLICY"); }
        if (hasWildcardAction) { permScore += 55; triggeredRules.add("PERM_WILDCARD_ACTION"); }
        if (hasWildcardRes) { permScore += 25; triggeredRules.add("PERM_WILDCARD_RESOURCE"); }
        if (hasIamMod) { permScore += 35; triggeredRules.add("PERM_IAM_MODIFICATION"); }
        permScore = Math.min(100.0, permScore);

        // 2. Credential Risk (25%)
        double credScore = 0;
        int maxActiveKeyAge = credentials.stream()
                .filter(c -> "Active".equalsIgnoreCase(c.getStatus()))
                .mapToInt(CredentialMetadata::getAgeDays)
                .max().orElse(0);
        boolean hasNonCompliantKey = credentials.stream().anyMatch(c -> !c.isRotationCompliant());
        boolean hasUnusedActiveKey = credentials.stream().anyMatch(c -> c.getAnomalies().contains("ACTIVE_KEY_NEVER_USED"));
        boolean hasMultipleActiveKeys = credentials.stream().anyMatch(c -> c.getAnomalies().contains("MULTIPLE_ACTIVE_ACCESS_KEYS"));

        if (maxActiveKeyAge > 180) { credScore += 85; triggeredRules.add("CRED_KEY_OVER_180D"); }
        else if (hasNonCompliantKey) { credScore += 60; triggeredRules.add("CRED_KEY_OVER_90D"); }
        if (hasUnusedActiveKey) { credScore += 25; triggeredRules.add("CRED_ACTIVE_KEY_NEVER_USED"); }
        if (hasMultipleActiveKeys) { credScore += 20; triggeredRules.add("CRED_MULTIPLE_ACTIVE_KEYS"); }
        credScore = Math.min(100.0, credScore);

        // 3. Lifecycle Risk (20%)
        double lifecycleScore = 0;
        if (!identity.isPresentInLastScan()) {
            lifecycleScore += 80;
            triggeredRules.add("LIFECYCLE_MISSING_FROM_COMPLETE_SCAN");
        }
        if (identity.getLifecycleState() == LifecycleState.REVIEW_REQUIRED) {
            lifecycleScore += 50;
            triggeredRules.add("LIFECYCLE_REVIEW_REQUIRED");
        } else if (identity.getLifecycleState() == LifecycleState.DISCOVERED) {
            lifecycleScore += 30;
            triggeredRules.add("LIFECYCLE_UNCLASSIFIED");
        }
        lifecycleScore = Math.min(100.0, lifecycleScore);

        // 4. Ownership Risk (15%)
        double ownershipScore = 0;
        if (!hasVerifiedOwner) {
            ownershipScore = identity.getEnvironment() == EnvironmentType.PRODUCTION ? 90.0 : 60.0;
            triggeredRules.add(identity.getEnvironment() == EnvironmentType.PRODUCTION
                    ? "OWNERSHIP_UNOWNED_PRODUCTION"
                    : "OWNERSHIP_UNOWNED");
        }

        // 5. Activity Risk (10%)
        double activityScore = 0;
        ActivityRecord latestActivity = activities.isEmpty() ? null : activities.get(0);
        if (latestActivity == null || "INSUFFICIENT_EVIDENCE".equals(latestActivity.getTelemetryStatus())) {
            activityScore = 35.0;
            triggeredRules.add("ACTIVITY_INSUFFICIENT_TELEMETRY");
        } else if (latestActivity.isInactivityCandidate()) {
            activityScore = 75.0;
            triggeredRules.add("ACTIVITY_INACTIVE_CANDIDATE");
        }

        double weighted = (permScore * 0.30)
                + (credScore * 0.25)
                + (lifecycleScore * 0.20)
                + (ownershipScore * 0.15)
                + (activityScore * 0.10);

        // Mandatory Escalation Rules so critical risks cannot be hidden by averaging
        boolean escalationApplied = false;
        String escalationReason = null;

        if (hasAdmin && !hasVerifiedOwner && identity.getEnvironment() == EnvironmentType.PRODUCTION) {
            weighted = Math.max(weighted, 85.0);
            escalationApplied = true;
            escalationReason = "Escalated to CRITICAL: Administrative privileges on an unowned PRODUCTION identity.";
            triggeredRules.add("ESCALATION_UNOWNED_PROD_ADMIN");
        } else if (hasAdmin && (maxActiveKeyAge > 180 || hasBroadTrust)) {
            weighted = Math.max(weighted, 82.0);
            escalationApplied = true;
            escalationReason = "Escalated to CRITICAL: Administrative privileges combined with stale (>180d) credential or broad trust policy.";
            triggeredRules.add("ESCALATION_ADMIN_COMPOUND_EXPOSURE");
        } else if (hasBroadTrust && hasWildcardPrincipal) {
            weighted = Math.max(weighted, 78.0);
            escalationApplied = true;
            escalationReason = "Escalated to CRITICAL: Role trust policy permits wildcard (*) principal.";
            triggeredRules.add("ESCALATION_WILDCARD_TRUST");
        }

        BigDecimal overallScore = BigDecimal.valueOf(weighted).setScale(2, RoundingMode.HALF_UP);
        RiskSeverity severity = mapSeverity(overallScore.doubleValue());

        // Confidence score based on telemetry & effective permission completeness
        double confidence = 60.0;
        if (latestActivity != null && latestActivity.isTelemetryAvailable()) confidence += 20.0;
        if (permissions.isEmpty() || permissions.stream().allMatch(IdentityPermission::isEffectivePermissionsComplete)) {
            confidence += 20.0;
        }
        BigDecimal confidenceScore = BigDecimal.valueOf(Math.min(100.0, confidence)).setScale(2, RoundingMode.HALF_UP);

        Map<String, Object> explanation = new LinkedHashMap<>();
        explanation.put("formula", "0.30*Permission + 0.25*Credential + 0.20*Lifecycle + 0.15*Ownership + 0.10*Activity");
        explanation.put("weights", Map.of("permission", 0.30, "credential", 0.25, "lifecycle", 0.20, "ownership", 0.15, "activity", 0.10));
        explanation.put("dimensionScores", Map.of(
                "permission", permScore,
                "credential", credScore,
                "lifecycle", lifecycleScore,
                "ownership", ownershipScore,
                "activity", activityScore
        ));
        explanation.put("escalationApplied", escalationApplied);
        if (escalationReason != null) explanation.put("escalationReason", escalationReason);

        RiskAssessment assessment = new RiskAssessment();
        assessment.setOrganizationId(orgId);
        assessment.setIdentityId(identityId);
        assessment.setOverallScore(overallScore);
        assessment.setSeverity(severity);
        assessment.setPermissionScore(BigDecimal.valueOf(permScore).setScale(2, RoundingMode.HALF_UP));
        assessment.setCredentialScore(BigDecimal.valueOf(credScore).setScale(2, RoundingMode.HALF_UP));
        assessment.setLifecycleScore(BigDecimal.valueOf(lifecycleScore).setScale(2, RoundingMode.HALF_UP));
        assessment.setOwnershipScore(BigDecimal.valueOf(ownershipScore).setScale(2, RoundingMode.HALF_UP));
        assessment.setActivityScore(BigDecimal.valueOf(activityScore).setScale(2, RoundingMode.HALF_UP));
        assessment.setConfidenceScore(confidenceScore);
        assessment.setCalculationVersion(CALCULATION_VERSION);
        assessment.setEscalationApplied(escalationApplied);
        assessment.setEscalationReason(escalationReason);
        assessment.setTriggeredRules(triggeredRules);
        assessment.setExplanation(explanation);
        assessment = riskRepository.save(assessment);

        identity.setRiskScore(overallScore);
        identity.setRiskSeverity(severity);
        identity.setConfidenceScore(confidenceScore);
        identity.setLastAssessedAt(Instant.now());
        identityRepository.save(identity);

        findingService.syncFindingsForIdentity(
                identity, assessment, permissions, credentials, latestActivity, hasVerifiedOwner
        );
        lifecycleService.evaluateAutomatedTriggers(
                identity, hasVerifiedOwner, permissions, credentials, latestActivity
        );

        return assessment;
    }

    @Transactional(readOnly = true)
    public PageResponse<RiskAssessment> listAssessments(int page, int size) {
        UUID orgId = TenantContext.requireOrganizationId();
        int clampedSize = Math.min(Math.max(size, 1), 100);
        return PageResponse.from(
                riskRepository.findByOrganizationIdOrderByAssessedAtDesc(
                        orgId, PageRequest.of(Math.max(page, 0), clampedSize)
                )
        );
    }

    @Transactional(readOnly = true)
    public RiskAssessment getLatestForIdentity(UUID identityId) {
        UUID orgId = TenantContext.requireOrganizationId();
        return riskRepository.findFirstByOrganizationIdAndIdentityIdOrderByAssessedAtDesc(orgId, identityId)
                .orElseThrow(() -> new ResourceNotFoundException("No risk assessment found for identity"));
    }

    private RiskSeverity mapSeverity(double score) {
        if (score >= 75.0) return RiskSeverity.CRITICAL;
        if (score >= 50.0) return RiskSeverity.HIGH;
        if (score >= 25.0) return RiskSeverity.MEDIUM;
        return RiskSeverity.LOW;
    }
}

