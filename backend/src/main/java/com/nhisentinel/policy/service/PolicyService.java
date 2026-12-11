package com.nhisentinel.policy.service;

import com.nhisentinel.audit.service.AuditService;
import com.nhisentinel.common.exception.ResourceNotFoundException;
import com.nhisentinel.common.security.TenantContext;
import com.nhisentinel.inventory.entity.RiskSeverity;
import com.nhisentinel.policy.dto.UpdatePolicyRequest;
import com.nhisentinel.policy.entity.Policy;
import com.nhisentinel.policy.entity.PolicyVersion;
import com.nhisentinel.policy.repository.PolicyRepository;
import com.nhisentinel.policy.repository.PolicyVersionRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class PolicyService {

    private final PolicyRepository policyRepository;
    private final PolicyVersionRepository versionRepository;
    private final AuditService auditService;

    public PolicyService(
            PolicyRepository policyRepository,
            PolicyVersionRepository versionRepository,
            AuditService auditService) {
        this.policyRepository = policyRepository;
        this.versionRepository = versionRepository;
        this.auditService = auditService;
    }

    @Transactional
    public List<Policy> listPolicies() {
        UUID orgId = TenantContext.requireOrganizationId();
        ensureDefaultPolicies(orgId);
        return policyRepository.findByOrganizationIdOrderByCategoryAscNameAsc(orgId);
    }

    @Transactional
    public Policy updatePolicy(UUID policyId, UpdatePolicyRequest request) {
        TenantContext.PrincipalInfo principal = TenantContext.require();
        UUID orgId = principal.organizationId();

        Policy policy = policyRepository.findByIdAndOrganizationId(policyId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Policy not found"));

        int nextVersion = policy.getCurrentVersion() + 1;
        policy.setEnabled(request.enabled());
        policy.setSeverity(request.severity());
        policy.setApprovalRequired(request.approvalRequired());
        policy.setAutoEnforce(request.autoEnforce());
        if (request.conditions() != null) {
            policy.setConditions(request.conditions());
        }
        policy.setCurrentVersion(nextVersion);
        policy = policyRepository.save(policy);

        PolicyVersion version = new PolicyVersion();
        version.setOrganizationId(orgId);
        version.setPolicyId(policy.getId());
        version.setVersionNumber(nextVersion);
        version.setSeverity(policy.getSeverity());
        version.setApprovalRequired(policy.isApprovalRequired());
        version.setAutoEnforce(policy.isAutoEnforce());
        version.setConditions(policy.getConditions());
        version.setChangedByUserId(principal.userId());
        versionRepository.save(version);

        auditService.recordCurrentActor(
                "POLICY_UPDATED",
                "POLICY",
                policyId.toString(),
                "SUCCESS",
                Map.of("policyKey", policy.getPolicyKey(), "version", nextVersion, "enabled", policy.isEnabled())
        );

        return policy;
    }

    @Transactional
    public void ensureDefaultPolicies(UUID orgId) {
        seedIfMissing(orgId, "POL_PROD_OWNER_REQUIRED",
                "Production Verified Owner Required",
                "All non-human identities in PRODUCTION must have a verified administrative owner.",
                "OWNERSHIP", "PRODUCTION", RiskSeverity.HIGH,
                "Assign a verified owner via Identity Details governance controls.",
                true, false, Map.of("requireVerifiedOwner", true, "environment", "PRODUCTION"));

        seedIfMissing(orgId, "POL_NO_ADMIN_WILDCARD",
                "Restrict Administrative & Wildcard Privileges",
                "Non-human identities must not hold unrestricted AdministratorAccess or wildcard (*:*) permissions.",
                "PERMISSIONS", "ALL_IDENTITIES", RiskSeverity.CRITICAL,
                "Propose least-privilege policy scoping.",
                true, false, Map.of("disallowAdmin", true, "disallowWildcardAction", true));

        seedIfMissing(orgId, "POL_CREDENTIAL_ROTATION_90D",
                "Access Key 90-Day Rotation Policy",
                "Active IAM access keys must be rotated at least every 90 days.",
                "CREDENTIALS", "ALL_IDENTITIES", RiskSeverity.HIGH,
                "Rotate aging access keys or migrate to short-lived IAM roles.",
                true, false, Map.of("maxAgeDays", 90));

        seedIfMissing(orgId, "POL_PERIODIC_REVIEW_90D",
                "Periodic Governance Review (90 Days)",
                "All active non-human identities must undergo periodic review every 90 days.",
                "LIFECYCLE", "ALL_IDENTITIES", RiskSeverity.MEDIUM,
                "Complete periodic review workflow to confirm continued business need.",
                true, false, Map.of("reviewCadenceDays", 90));
    }

    private void seedIfMissing(UUID orgId, String key, String name, String desc, String category,
                               String scope, RiskSeverity severity, String remediation,
                               boolean approvalRequired, boolean autoEnforce, Map<String, Object> conditions) {
        if (policyRepository.existsByOrganizationIdAndPolicyKey(orgId, key)) {
            return;
        }
        Policy p = new Policy();
        p.setOrganizationId(orgId);
        p.setPolicyKey(key);
        p.setName(name);
        p.setDescription(desc);
        p.setCategory(category);
        p.setScope(scope);
        p.setSeverity(severity);
        p.setRecommendedRemediation(remediation);
        p.setApprovalRequired(approvalRequired);
        p.setAutoEnforce(autoEnforce);
        p.setEnabled(true);
        p.setCurrentVersion(1);
        p.setConditions(conditions);
        p = policyRepository.save(p);

        PolicyVersion v1 = new PolicyVersion();
        v1.setOrganizationId(orgId);
        v1.setPolicyId(p.getId());
        v1.setVersionNumber(1);
        v1.setSeverity(severity);
        v1.setApprovalRequired(approvalRequired);
        v1.setAutoEnforce(autoEnforce);
        v1.setConditions(conditions);
        versionRepository.save(v1);
    }
}

