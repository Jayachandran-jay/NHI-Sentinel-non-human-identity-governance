package com.nhisentinel.remediation.dto;

import com.nhisentinel.remediation.entity.OperationalMode;
import com.nhisentinel.remediation.entity.RemediationActionType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.Map;
import java.util.UUID;

public record CreateRemediationPlanRequest(
        @NotNull(message = "Identity ID is required")
        UUID identityId,

        UUID findingId,

        @NotNull(message = "Action type is required")
        RemediationActionType actionType,

        OperationalMode operationalMode,

        @NotBlank(message = "Title is required")
        @Size(max = 255)
        String title,

        @NotBlank(message = "Rationale is required")
        String rationale,

        Map<String, Object> targetParameters
) {}

