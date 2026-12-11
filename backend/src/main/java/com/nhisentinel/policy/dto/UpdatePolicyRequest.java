package com.nhisentinel.policy.dto;

import com.nhisentinel.inventory.entity.RiskSeverity;
import jakarta.validation.constraints.NotNull;

import java.util.Map;

public record UpdatePolicyRequest(
        @NotNull Boolean enabled,
        @NotNull RiskSeverity severity,
        @NotNull Boolean approvalRequired,
        @NotNull Boolean autoEnforce,
        Map<String, Object> conditions
) {}

