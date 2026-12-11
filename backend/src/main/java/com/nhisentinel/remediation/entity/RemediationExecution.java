package com.nhisentinel.remediation.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "remediation_executions")
public class RemediationExecution {

    @Id
    private UUID id;

    @Column(name = "organization_id", nullable = false)
    private UUID organizationId;

    @Column(name = "remediation_plan_id", nullable = false)
    private UUID remediationPlanId;

    @Column(name = "idempotency_key", nullable = false, unique = true, length = 128)
    private String idempotencyKey;

    @Column(nullable = false, length = 32)
    private String status;

    @Column(name = "verification_status", nullable = false, length = 32)
    private String verificationStatus;

    @Column(name = "verification_details")
    private String verificationDetails;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "execution_logs", columnDefinition = "jsonb", nullable = false)
    private List<String> executionLogs = List.of();

    @Column(name = "error_message")
    private String errorMessage;

    @Column(name = "executed_by_user_id")
    private UUID executedByUserId;

    @Column(name = "executed_by_email", length = 255)
    private String executedByEmail;

    @Column(name = "executed_at", nullable = false, updatable = false)
    private Instant executedAt;

    @PrePersist
    void prePersist() {
        if (id == null) id = UUID.randomUUID();
        if (executedAt == null) executedAt = Instant.now();
        if (executionLogs == null) executionLogs = List.of();
    }

    public UUID getId() { return id; }
    public UUID getOrganizationId() { return organizationId; }
    public void setOrganizationId(UUID organizationId) { this.organizationId = organizationId; }
    public UUID getRemediationPlanId() { return remediationPlanId; }
    public void setRemediationPlanId(UUID remediationPlanId) { this.remediationPlanId = remediationPlanId; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public void setIdempotencyKey(String idempotencyKey) { this.idempotencyKey = idempotencyKey; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getVerificationStatus() { return verificationStatus; }
    public void setVerificationStatus(String verificationStatus) { this.verificationStatus = verificationStatus; }
    public String getVerificationDetails() { return verificationDetails; }
    public void setVerificationDetails(String verificationDetails) { this.verificationDetails = verificationDetails; }
    public List<String> getExecutionLogs() { return executionLogs; }
    public void setExecutionLogs(List<String> executionLogs) { this.executionLogs = executionLogs; }
    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
    public UUID getExecutedByUserId() { return executedByUserId; }
    public void setExecutedByUserId(UUID executedByUserId) { this.executedByUserId = executedByUserId; }
    public String getExecutedByEmail() { return executedByEmail; }
    public void setExecutedByEmail(String executedByEmail) { this.executedByEmail = executedByEmail; }
    public Instant getExecutedAt() { return executedAt; }
}

