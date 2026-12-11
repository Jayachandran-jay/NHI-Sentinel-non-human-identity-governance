package com.nhisentinel.approval.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "approvals")
public class Approval {

    @Id
    private UUID id;

    @Column(name = "organization_id", nullable = false)
    private UUID organizationId;

    @Column(name = "remediation_plan_id", nullable = false)
    private UUID remediationPlanId;

    @Column(nullable = false, length = 24)
    private String decision; // APPROVED or REJECTED

    @Column(name = "bound_action_type", nullable = false, length = 48)
    private String boundActionType;

    @Column(name = "bound_target_identity_id", nullable = false)
    private UUID boundTargetIdentityId;

    @Column(name = "bound_plan_hash", nullable = false, length = 128)
    private String boundPlanHash;

    @Column(name = "approver_user_id", nullable = false)
    private UUID approverUserId;

    @Column(name = "approver_email", nullable = false, length = 255)
    private String approverEmail;

    private String comments;

    @Column(name = "decided_at", nullable = false, updatable = false)
    private Instant decidedAt;

    @PrePersist
    void prePersist() {
        if (id == null) id = UUID.randomUUID();
        if (decidedAt == null) decidedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getOrganizationId() { return organizationId; }
    public void setOrganizationId(UUID organizationId) { this.organizationId = organizationId; }
    public UUID getRemediationPlanId() { return remediationPlanId; }
    public void setRemediationPlanId(UUID remediationPlanId) { this.remediationPlanId = remediationPlanId; }
    public String getDecision() { return decision; }
    public void setDecision(String decision) { this.decision = decision; }
    public String getBoundActionType() { return boundActionType; }
    public void setBoundActionType(String boundActionType) { this.boundActionType = boundActionType; }
    public UUID getBoundTargetIdentityId() { return boundTargetIdentityId; }
    public void setBoundTargetIdentityId(UUID boundTargetIdentityId) { this.boundTargetIdentityId = boundTargetIdentityId; }
    public String getBoundPlanHash() { return boundPlanHash; }
    public void setBoundPlanHash(String boundPlanHash) { this.boundPlanHash = boundPlanHash; }
    public UUID getApproverUserId() { return approverUserId; }
    public void setApproverUserId(UUID approverUserId) { this.approverUserId = approverUserId; }
    public String getApproverEmail() { return approverEmail; }
    public void setApproverEmail(String approverEmail) { this.approverEmail = approverEmail; }
    public String getComments() { return comments; }
    public void setComments(String comments) { this.comments = comments; }
    public Instant getDecidedAt() { return decidedAt; }
}

