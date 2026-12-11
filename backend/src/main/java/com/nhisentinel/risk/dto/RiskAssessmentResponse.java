package com.nhisentinel.risk.dto;

import com.nhisentinel.inventory.entity.RiskSeverity;
import com.nhisentinel.risk.entity.RiskAssessment;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record RiskAssessmentResponse(
        UUID id,
        UUID identityId,
        BigDecimal overallScore,
        RiskSeverity severity,
        BigDecimal permissionScore,
        BigDecimal credentialScore,
        BigDecimal lifecycleScore,
        BigDecimal ownershipScore,
        BigDecimal activityScore,
        BigDecimal confidenceScore,
        String calculationVersion,
        boolean escalationApplied,
        String escalationReason,
        List<String> triggeredRules,
        Map<String, Object> explanation,
        Instant assessedAt
) {
    public static RiskAssessmentResponse from(RiskAssessment r) {
        return new RiskAssessmentResponse(
                r.getId(),
                r.getIdentityId(),
                r.getOverallScore(),
                r.getSeverity(),
                r.getPermissionScore(),
                r.getCredentialScore(),
                r.getLifecycleScore(),
                r.getOwnershipScore(),
                r.getActivityScore(),
                r.getConfidenceScore(),
                r.getCalculationVersion(),
                r.isEscalationApplied(),
                r.getEscalationReason(),
                r.getTriggeredRules(),
                r.getExplanation(),
                r.getAssessedAt()
        );
    }
}

