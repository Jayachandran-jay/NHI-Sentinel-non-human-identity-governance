package com.nhisentinel.policy.dto;

import com.nhisentinel.inventory.entity.RiskSeverity;
import com.nhisentinel.policy.entity.Policy;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record PolicyResponse(
        UUID id,
        String policyKey,
        String name,
        String description,
        String category,
        String scope,
        RiskSeverity severity,
        String recommendedRemediation,
        boolean approvalRequired,
        boolean autoEnforce,
        boolean enabled,
        int currentVersion,
        Map<String, Object> conditions,
        Instant updatedAt
) {
    public static PolicyResponse from(Policy p) {
        return new PolicyResponse(
                p.getId(),
                p.getPolicyKey(),
                p.getName(),
                p.getDescription(),
                p.getCategory(),
                p.getScope(),
                p.getSeverity(),
                p.getRecommendedRemediation(),
                p.isApprovalRequired(),
                p.isAutoEnforce(),
                p.isEnabled(),
                p.getCurrentVersion(),
                p.getConditions(),
                p.getUpdatedAt()
        );
    }
}

