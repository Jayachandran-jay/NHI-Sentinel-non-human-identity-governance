package com.nhisentinel.remediation.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "remediation_plans")
public class RemediationPlan {

    @Id
    private UUID id;

    @Column(name = "organization_id", nullable = false)
    private UUID organizationId;

    @Column(name = "identity_id", nullable = false)
    private UUID identityId;

    @Column(name = "finding_id")
    private UUID findingId;

    @Enumerated(EnumType.STRING)
    @Column(name = "action_type", nullable = false, length = 48)
    private RemediationActionType actionType;

    @Enumerated(EnumType.STRING)
    @Column(name = "operational_mode", nullable = false, length = 24)
    private OperationalMode operationalMode = OperationalMode.OBSERVE;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private RemediationPlanStatus status = RemediationPlanStatus.PROPOSED;

    @Column(nullable = false, length = 255)
    private String title;

    @Column(nullable = false)
    private String rationale;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "target_parameters", columnDefinition = "jsonb", nullable = false)
    private Map<String, Object> targetParameters = Map.of();

    @Column(name = "plan_hash", nullable = false, length = 128)
    private String planHash;

    @Column(name = "snapshot_observed_at", nullable = false)
    private Instant snapshotObservedAt;

    @Column(name = "approval_required", nullable = false)
    private boolean approvalRequired = true;

    @Column(name = "destructive_action", nullable = false)
    private boolean destructiveAction = false;

    @Column(name = "proposed_by_user_id")
    private UUID proposedByUserId;

    @Column(name = "proposed_by_email", length = 255)
    private String proposedByEmail;

    @Column(name = "expires_at", nullable = false)
    private Instant expiresAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    void prePersist() {
        if (id == null) id = UUID.randomUUID();
        Instant now = Instant.now();
        if (createdAt == null) createdAt = now;
        updatedAt = now;
        if (targetParameters == null) targetParameters = Map.of();
    }

    @PreUpdate
    void preUpdate() {
        updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getOrganizationId() { return organizationId; }
    public void setOrganizationId(UUID organizationId) { this.organizationId = organizationId; }
    public UUID getIdentityId() { return identityId; }
    public void setIdentityId(UUID identityId) { this.identityId = identityId; }
    public UUID getFindingId() { return findingId; }
    public void setFindingId(UUID findingId) { this.findingId = findingId; }
    public RemediationActionType getActionType() { return actionType; }
    public void setActionType(RemediationActionType actionType) { this.actionType = actionType; }
    public OperationalMode getOperationalMode() { return operationalMode; }
    public void setOperationalMode(OperationalMode operationalMode) { this.operationalMode = operationalMode; }
    public RemediationPlanStatus getStatus() { return status; }
    public void setStatus(RemediationPlanStatus status) { this.status = status; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getRationale() { return rationale; }
    public void setRationale(String rationale) { this.rationale = rationale; }
    public Map<String, Object> getTargetParameters() { return targetParameters; }
    public void setTargetParameters(Map<String, Object> targetParameters) { this.targetParameters = targetParameters; }
    public String getPlanHash() { return planHash; }
    public void setPlanHash(String planHash) { this.planHash = planHash; }
    public Instant getSnapshotObservedAt() { return snapshotObservedAt; }
    public void setSnapshotObservedAt(Instant snapshotObservedAt) { this.snapshotObservedAt = snapshotObservedAt; }
    public boolean isApprovalRequired() { return approvalRequired; }
    public void setApprovalRequired(boolean approvalRequired) { this.approvalRequired = approvalRequired; }
    public boolean isDestructiveAction() { return destructiveAction; }
    public void setDestructiveAction(boolean destructiveAction) { this.destructiveAction = destructiveAction; }
    public UUID getProposedByUserId() { return proposedByUserId; }
    public void setProposedByUserId(UUID proposedByUserId) { this.proposedByUserId = proposedByUserId; }
    public String getProposedByEmail() { return proposedByEmail; }
    public void setProposedByEmail(String proposedByEmail) { this.proposedByEmail = proposedByEmail; }
    public Instant getExpiresAt() { return expiresAt; }
    public void setExpiresAt(Instant expiresAt) { this.expiresAt = expiresAt; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}

