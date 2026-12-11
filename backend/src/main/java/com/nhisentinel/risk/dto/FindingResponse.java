package com.nhisentinel.risk.dto;

import com.nhisentinel.inventory.entity.RiskSeverity;
import com.nhisentinel.risk.entity.Finding;
import com.nhisentinel.risk.entity.FindingStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record FindingResponse(
        UUID id,
        UUID identityId,
        UUID riskAssessmentId,
        String findingKey,
        String title,
        String description,
        RiskSeverity severity,
        FindingStatus status,
        BigDecimal confidenceScore,
        String recommendedAction,
        Map<String, Object> evidence,
        Instant firstDetectedAt,
        Instant lastDetectedAt,
        Instant resolvedAt
) {
    public static FindingResponse from(Finding f) {
        return new FindingResponse(
                f.getId(),
                f.getIdentityId(),
                f.getRiskAssessmentId(),
                f.getFindingKey(),
                f.getTitle(),
                f.getDescription(),
                f.getSeverity(),
                f.getStatus(),
                f.getConfidenceScore(),
                f.getRecommendedAction(),
                f.getEvidence(),
                f.getFirstDetectedAt(),
                f.getLastDetectedAt(),
                f.getResolvedAt()
        );
    }
}

