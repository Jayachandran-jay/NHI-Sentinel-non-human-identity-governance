package com.nhisentinel.remediation.dto;

import com.nhisentinel.approval.entity.Approval;

import java.time.Instant;
import java.util.UUID;

public record ApprovalResponse(
        UUID id,
        UUID remediationPlanId,
        String decision,
        String boundActionType,
        UUID boundTargetIdentityId,
        String boundPlanHash,
        String approverEmail,
        String comments,
        Instant decidedAt
) {
    public static ApprovalResponse from(Approval a) {
        return new ApprovalResponse(
                a.getId(),
                a.getRemediationPlanId(),
                a.getDecision(),
                a.getBoundActionType(),
                a.getBoundTargetIdentityId(),
                a.getBoundPlanHash(),
                a.getApproverEmail(),
                a.getComments(),
                a.getDecidedAt()
        );
    }
}

