package com.nhisentinel.risk.entity;

import com.nhisentinel.inventory.entity.RiskSeverity;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "risk_assessments")
public class RiskAssessment {

    @Id
    private UUID id;

    @Column(name = "organization_id", nullable = false)
    private UUID organizationId;

    @Column(name = "identity_id", nullable = false)
    private UUID identityId;

    @Column(name = "overall_score", nullable = false, precision = 5, scale = 2)
    private BigDecimal overallScore;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private RiskSeverity severity;

    @Column(name = "permission_score", nullable = false, precision = 5, scale = 2)
    private BigDecimal permissionScore;

    @Column(name = "credential_score", nullable = false, precision = 5, scale = 2)
    private BigDecimal credentialScore;

    @Column(name = "lifecycle_score", nullable = false, precision = 5, scale = 2)
    private BigDecimal lifecycleScore;

    @Column(name = "ownership_score", nullable = false, precision = 5, scale = 2)
    private BigDecimal ownershipScore;

    @Column(name = "activity_score", nullable = false, precision = 5, scale = 2)
    private BigDecimal activityScore;

    @Column(name = "confidence_score", nullable = false, precision = 5, scale = 2)
    private BigDecimal confidenceScore;

    @Column(name = "calculation_version", nullable = false, length = 32)
    private String calculationVersion = "v1.0.0";

    @Column(name = "escalation_applied", nullable = false)
    private boolean escalationApplied;

    @Column(name = "escalation_reason")
    private String escalationReason;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "triggered_rules", columnDefinition = "jsonb", nullable = false)
    private List<String> triggeredRules = List.of();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb", nullable = false)
    private Map<String, Object> explanation = Map.of();

    @Column(name = "assessed_at", nullable = false)
    private Instant assessedAt;

    @PrePersist
    void prePersist() {
        if (id == null) id = UUID.randomUUID();
        if (assessedAt == null) assessedAt = Instant.now();
        if (triggeredRules == null) triggeredRules = List.of();
        if (explanation == null) explanation = Map.of();
    }

    public UUID getId() { return id; }
    public UUID getOrganizationId() { return organizationId; }
    public void setOrganizationId(UUID organizationId) { this.organizationId = organizationId; }
    public UUID getIdentityId() { return identityId; }
    public void setIdentityId(UUID identityId) { this.identityId = identityId; }
    public BigDecimal getOverallScore() { return overallScore; }
    public void setOverallScore(BigDecimal overallScore) { this.overallScore = overallScore; }
    public RiskSeverity getSeverity() { return severity; }
    public void setSeverity(RiskSeverity severity) { this.severity = severity; }
    public BigDecimal getPermissionScore() { return permissionScore; }
    public void setPermissionScore(BigDecimal permissionScore) { this.permissionScore = permissionScore; }
    public BigDecimal getCredentialScore() { return credentialScore; }
    public void setCredentialScore(BigDecimal credentialScore) { this.credentialScore = credentialScore; }
    public BigDecimal getLifecycleScore() { return lifecycleScore; }
    public void setLifecycleScore(BigDecimal lifecycleScore) { this.lifecycleScore = lifecycleScore; }
    public BigDecimal getOwnershipScore() { return ownershipScore; }
    public void setOwnershipScore(BigDecimal ownershipScore) { this.ownershipScore = ownershipScore; }
    public BigDecimal getActivityScore() { return activityScore; }
    public void setActivityScore(BigDecimal activityScore) { this.activityScore = activityScore; }
    public BigDecimal getConfidenceScore() { return confidenceScore; }
    public void setConfidenceScore(BigDecimal confidenceScore) { this.confidenceScore = confidenceScore; }
    public String getCalculationVersion() { return calculationVersion; }
    public void setCalculationVersion(String calculationVersion) { this.calculationVersion = calculationVersion; }
    public boolean isEscalationApplied() { return escalationApplied; }
    public void setEscalationApplied(boolean escalationApplied) { this.escalationApplied = escalationApplied; }
    public String getEscalationReason() { return escalationReason; }
    public void setEscalationReason(String escalationReason) { this.escalationReason = escalationReason; }
    public List<String> getTriggeredRules() { return triggeredRules; }
    public void setTriggeredRules(List<String> triggeredRules) { this.triggeredRules = triggeredRules; }
    public Map<String, Object> getExplanation() { return explanation; }
    public void setExplanation(Map<String, Object> explanation) { this.explanation = explanation; }
    public Instant getAssessedAt() { return assessedAt; }
}

