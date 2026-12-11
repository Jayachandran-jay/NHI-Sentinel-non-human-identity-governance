package com.nhisentinel.reporting.dto;

import com.nhisentinel.audit.dto.AuditEventResponse;
import com.nhisentinel.cloudaccount.dto.ScanJobResponse;
import com.nhisentinel.risk.dto.FindingResponse;

import java.util.List;
import java.util.Map;

public record DashboardSummaryResponse(
        long totalCloudAccounts,
        long connectedAccounts,
        long pendingValidationAccounts,
        long failedValidationAccounts,
        long totalScans,
        long discoveredIdentities,
        long highRiskIdentities,
        long criticalFindings,
        long unownedIdentities,
        long credentialsRequiringReview,
        long pendingApprovals,
        long overdueLifecycleReviews,
        Map<String, Long> riskDistribution,
        Map<String, Long> identityTypeDistribution,
        List<FindingResponse> recentFindings,
        List<ScanJobResponse> recentScans,
        List<AuditEventResponse> recentAuditEvents
) {}
