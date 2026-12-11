package com.nhisentinel.policy.entity;

import com.nhisentinel.inventory.entity.RiskSeverity;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "policies")
public class Policy {

    @Id
    private UUID id;

    @Column(name = "organization_id", nullable = false)
    private UUID organizationId;

    @Column(name = "policy_key", nullable = false, length = 128)
    private String policyKey;

    @Column(nullable = false, length = 200)
    private String name;

    @Column(nullable = false)
    private String description;

    @Column(nullable = false, length = 48)
    private String category;

    @Column(nullable = false, length = 64)
    private String scope = "ALL_IDENTITIES";

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private RiskSeverity severity;

    @Column(name = "recommended_remediation", nullable = false)
    private String recommendedRemediation;

    @Column(name = "approval_required", nullable = false)
    private boolean approvalRequired = true;

    @Column(name = "auto_enforce", nullable = false)
    private boolean autoEnforce = false;

    @Column(nullable = false)
    private boolean enabled = true;

    @Column(name = "current_version", nullable = false)
    private int currentVersion = 1;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb", nullable = false)
    private Map<String, Object> conditions = Map.of();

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
        if (conditions == null) conditions = Map.of();
    }

    @PreUpdate
    void preUpdate() {
        updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public UUID getOrganizationId() { return organizationId; }
    public void setOrganizationId(UUID organizationId) { this.organizationId = organizationId; }
    public String getPolicyKey() { return policyKey; }
    public void setPolicyKey(String policyKey) { this.policyKey = policyKey; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getScope() { return scope; }
    public void setScope(String scope) { this.scope = scope; }
    public RiskSeverity getSeverity() { return severity; }
    public void setSeverity(RiskSeverity severity) { this.severity = severity; }
    public String getRecommendedRemediation() { return recommendedRemediation; }
    public void setRecommendedRemediation(String recommendedRemediation) { this.recommendedRemediation = recommendedRemediation; }
    public boolean isApprovalRequired() { return approvalRequired; }
    public void setApprovalRequired(boolean approvalRequired) { this.approvalRequired = approvalRequired; }
    public boolean isAutoEnforce() { return autoEnforce; }
    public void setAutoEnforce(boolean autoEnforce) { this.autoEnforce = autoEnforce; }
    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public int getCurrentVersion() { return currentVersion; }
    public void setCurrentVersion(int currentVersion) { this.currentVersion = currentVersion; }
    public Map<String, Object> getConditions() { return conditions; }
    public void setConditions(Map<String, Object> conditions) { this.conditions = conditions; }
    public Instant getUpdatedAt() { return updatedAt; }
}

