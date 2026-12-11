package com.nhisentinel.remediation.dto;

import com.nhisentinel.remediation.entity.OperationalMode;
import com.nhisentinel.remediation.entity.RemediationActionType;
import com.nhisentinel.remediation.entity.RemediationPlan;
import com.nhisentinel.remediation.entity.RemediationPlanStatus;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public record RemediationPlanResponse(
        UUID id,
        UUID identityId,
        UUID findingId,
        RemediationActionType actionType,
        OperationalMode operationalMode,
        RemediationPlanStatus status,
        String title,
        String rationale,
        Map<String, Object> targetParameters,
        String planHash,
        Instant snapshotObservedAt,
        boolean approvalRequired,
        boolean destructiveAction,
        String proposedByEmail,
        Instant expiresAt,
        Instant createdAt,
        List<ApprovalResponse> approvals,
        List<RemediationExecutionResponse> executions
) {
    public static RemediationPlanResponse from(
            RemediationPlan plan,
            List<ApprovalResponse> approvals,
            List<RemediationExecutionResponse> executions) {
        return new RemediationPlanResponse(
                plan.getId(),
                plan.getIdentityId(),
                plan.getFindingId(),
                plan.getActionType(),
                plan.getOperationalMode(),
                plan.getStatus(),
                plan.getTitle(),
                plan.getRationale(),
                plan.getTargetParameters(),
                plan.getPlanHash(),
                plan.getSnapshotObservedAt(),
                plan.isApprovalRequired(),
                plan.isDestructiveAction(),
                plan.getProposedByEmail(),
                plan.getExpiresAt(),
                plan.getCreatedAt(),
                approvals,
                executions
        );
    }
}

