package com.nhisentinel.remediation.dto;

import com.nhisentinel.remediation.entity.RemediationExecution;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record RemediationExecutionResponse(
        UUID id,
        UUID remediationPlanId,
        String idempotencyKey,
        String status,
        String verificationStatus,
        String verificationDetails,
        List<String> executionLogs,
        String errorMessage,
        String executedByEmail,
        Instant executedAt
) {
    public static RemediationExecutionResponse from(RemediationExecution e) {
        return new RemediationExecutionResponse(
                e.getId(),
                e.getRemediationPlanId(),
                e.getIdempotencyKey(),
                e.getStatus(),
                e.getVerificationStatus(),
                e.getVerificationDetails(),
                e.getExecutionLogs(),
                e.getErrorMessage(),
                e.getExecutedByEmail(),
                e.getExecutedAt()
        );
    }
}

