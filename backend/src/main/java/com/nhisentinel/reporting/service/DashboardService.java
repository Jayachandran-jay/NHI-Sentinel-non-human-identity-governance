package com.nhisentinel.reporting.service;

import com.nhisentinel.audit.dto.AuditEventResponse;
import com.nhisentinel.audit.repository.AuditEventRepository;
import com.nhisentinel.cloudaccount.dto.ScanJobResponse;
import com.nhisentinel.cloudaccount.entity.ConnectionStatus;
import com.nhisentinel.cloudaccount.repository.CloudAccountRepository;
import com.nhisentinel.cloudaccount.repository.ScanJobRepository;
import com.nhisentinel.common.security.TenantContext;
import com.nhisentinel.credential.repository.CredentialMetadataRepository;
import com.nhisentinel.inventory.entity.IdentityType;
import com.nhisentinel.inventory.entity.RiskSeverity;
import com.nhisentinel.inventory.repository.NhiIdentityRepository;
import com.nhisentinel.remediation.entity.RemediationPlanStatus;
import com.nhisentinel.remediation.repository.RemediationPlanRepository;
import com.nhisentinel.reporting.dto.DashboardSummaryResponse;
import com.nhisentinel.risk.dto.FindingResponse;
import com.nhisentinel.risk.entity.FindingStatus;
import com.nhisentinel.risk.repository.FindingRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class DashboardService {

    private final CloudAccountRepository cloudAccountRepository;
    private final ScanJobRepository scanJobRepository;
    private final AuditEventRepository auditEventRepository;
    private final NhiIdentityRepository identityRepository;
    private final CredentialMetadataRepository credentialRepository;
    private final FindingRepository findingRepository;
    private final RemediationPlanRepository remediationPlanRepository;

    public DashboardService(
            CloudAccountRepository cloudAccountRepository,
            ScanJobRepository scanJobRepository,
            AuditEventRepository auditEventRepository,
            NhiIdentityRepository identityRepository,
            CredentialMetadataRepository credentialRepository,
            FindingRepository findingRepository,
            RemediationPlanRepository remediationPlanRepository) {
        this.cloudAccountRepository = cloudAccountRepository;
        this.scanJobRepository = scanJobRepository;
        this.auditEventRepository = auditEventRepository;
        this.identityRepository = identityRepository;
        this.credentialRepository = credentialRepository;
        this.findingRepository = findingRepository;
        this.remediationPlanRepository = remediationPlanRepository;
    }

    @Transactional(readOnly = true)
    public DashboardSummaryResponse getSummary() {
        UUID orgId = TenantContext.requireOrganizationId();

        long totalAccounts = cloudAccountRepository.countByOrganizationId(orgId);
        long connected = cloudAccountRepository.countByOrganizationIdAndConnectionStatus(orgId, ConnectionStatus.CONNECTED);
        long pending = cloudAccountRepository.countByOrganizationIdAndConnectionStatus(orgId, ConnectionStatus.PENDING_VALIDATION);
        long failed = cloudAccountRepository.countByOrganizationIdAndConnectionStatus(orgId, ConnectionStatus.VALIDATION_FAILED);
        long totalScans = scanJobRepository.countByOrganizationId(orgId);
        long discoveredIdentities = identityRepository.countByOrganizationId(orgId);
        long highRiskIdentities = identityRepository.countByOrganizationIdAndRiskSeverityIn(
                orgId, List.of(RiskSeverity.HIGH, RiskSeverity.CRITICAL));
        long criticalFindings = findingRepository.countByOrganizationIdAndStatusAndSeverity(
                orgId, FindingStatus.OPEN, RiskSeverity.CRITICAL);
        long unownedIdentities = identityRepository.countByOrganizationIdAndOwnerNameIsNull(orgId);
        long credentialsRequiringReview = credentialRepository.countDistinctNonCompliantIdentities(orgId);
        long overdueLifecycleReviews = identityRepository.countByOrganizationIdAndNextReviewDueAtBefore(orgId, Instant.now());
        long pendingApprovals = remediationPlanRepository.countByOrganizationIdAndStatus(orgId, RemediationPlanStatus.PENDING_APPROVAL);

        Map<String, Long> riskDistribution = new LinkedHashMap<>();
        for (RiskSeverity sev : RiskSeverity.values()) {
            riskDistribution.put(sev.name(), identityRepository.countByOrganizationIdAndRiskSeverity(orgId, sev));
        }

        Map<String, Long> typeDistribution = new LinkedHashMap<>();
        for (IdentityType type : IdentityType.values()) {
            long count = identityRepository.countByOrganizationIdAndIdentityType(orgId, type);
            if (count > 0) {
                typeDistribution.put(type.name(), count);
            }
        }

        var recentFindings = findingRepository.findAll(
                        (root, query, cb) -> cb.equal(root.get("organizationId"), orgId),
                        PageRequest.of(0, 6, Sort.by(Sort.Direction.DESC, "lastDetectedAt"))
                ).getContent().stream().map(FindingResponse::from).toList();

        var recentScans = scanJobRepository.findByOrganizationIdOrderByStartedAtDesc(orgId, PageRequest.of(0, 5))
                .getContent().stream().map(ScanJobResponse::from).toList();

        var recentAudit = auditEventRepository.findByOrganizationIdOrderByCreatedAtDesc(orgId, PageRequest.of(0, 8))
                .getContent().stream().map(AuditEventResponse::from).toList();

        return new DashboardSummaryResponse(
                totalAccounts,
                connected,
                pending,
                failed,
                totalScans,
                discoveredIdentities,
                highRiskIdentities,
                criticalFindings,
                unownedIdentities,
                credentialsRequiringReview,
                pendingApprovals,
                overdueLifecycleReviews,
                riskDistribution,
                typeDistribution,
                recentFindings,
                recentScans,
                recentAudit
        );
    }
}
