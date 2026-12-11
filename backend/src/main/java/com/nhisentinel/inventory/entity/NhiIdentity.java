package com.nhisentinel.inventory.entity;

import com.nhisentinel.cloudaccount.entity.EnvironmentType;
import com.nhisentinel.connector.CloudProvider;
import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "nhi_identities")
public class NhiIdentity {

    @Id
    private UUID id;

    @Column(name = "organization_id", nullable = false)
    private UUID organizationId;

    @Column(name = "cloud_account_id", nullable = false)
    private UUID cloudAccountId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private CloudProvider provider;

    @Column(name = "native_identity_id", nullable = false, length = 512)
    private String nativeIdentityId;

    @Enumerated(EnumType.STRING)
    @Column(name = "identity_type", nullable = false, length = 48)
    private IdentityType identityType;

    @Column(name = "display_name", nullable = false, length = 255)
    private String displayName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private EnvironmentType environment;

    @Column(name = "owner_name", length = 150)
    private String ownerName;

    @Column(name = "owner_email", length = 255)
    private String ownerEmail;

    @Column(name = "workload_association", length = 255)
    private String workloadAssociation;

    @Enumerated(EnumType.STRING)
    @Column(name = "lifecycle_state", nullable = false, length = 32)
    private LifecycleState lifecycleState = LifecycleState.DISCOVERED;

    @Column(name = "risk_score", precision = 5, scale = 2)
    private BigDecimal riskScore;

    @Enumerated(EnumType.STRING)
    @Column(name = "risk_severity", length = 24)
    private RiskSeverity riskSeverity;

    @Column(name = "confidence_score", precision = 5, scale = 2)
    private BigDecimal confidenceScore;

    @Column(name = "present_in_last_scan", nullable = false)
    private boolean presentInLastScan = true;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "permissions_metadata", columnDefinition = "jsonb", nullable = false)
    private Map<String, Object> permissionsMetadata = Map.of();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "credential_metadata", columnDefinition = "jsonb", nullable = false)
    private Map<String, Object> credentialMetadata = Map.of();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "activity_metadata", columnDefinition = "jsonb", nullable = false)
    private Map<String, Object> activityMetadata = Map.of();

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "discovery_metadata", columnDefinition = "jsonb", nullable = false)
    private Map<String, Object> discoveryMetadata = Map.of();

    @Column(name = "first_discovered_at", nullable = false, updatable = false)
    private Instant firstDiscoveredAt;

    @Column(name = "last_observed_at", nullable = false)
    private Instant lastObservedAt;

    @Column(name = "last_assessed_at")
    private Instant lastAssessedAt;

    @Column(name = "last_reviewed_at")
    private Instant lastReviewedAt;

    @Column(name = "next_review_due_at")
    private Instant nextReviewDueAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @PrePersist
    void prePersist() {
        if (id == null) id = UUID.randomUUID();
        Instant now = Instant.now();
        if (firstDiscoveredAt == null) firstDiscoveredAt = now;
        if (lastObservedAt == null) lastObservedAt = now;
        if (createdAt == null) createdAt = now;
        updatedAt = now;
        if (permissionsMetadata == null) permissionsMetadata = Map.of();
        if (credentialMetadata == null) credentialMetadata = Map.of();
        if (activityMetadata == null) activityMetadata = Map.of();
        if (discoveryMetadata == null) discoveryMetadata = Map.of();
    }

    @PreUpdate
    void preUpdate() {
        updatedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getOrganizationId() { return organizationId; }
    public void setOrganizationId(UUID organizationId) { this.organizationId = organizationId; }
    public UUID getCloudAccountId() { return cloudAccountId; }
    public void setCloudAccountId(UUID cloudAccountId) { this.cloudAccountId = cloudAccountId; }
    public CloudProvider getProvider() { return provider; }
    public void setProvider(CloudProvider provider) { this.provider = provider; }
    public String getNativeIdentityId() { return nativeIdentityId; }
    public void setNativeIdentityId(String nativeIdentityId) { this.nativeIdentityId = nativeIdentityId; }
    public IdentityType getIdentityType() { return identityType; }
    public void setIdentityType(IdentityType identityType) { this.identityType = identityType; }
    public String getDisplayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }
    public EnvironmentType getEnvironment() { return environment; }
    public void setEnvironment(EnvironmentType environment) { this.environment = environment; }
    public String getOwnerName() { return ownerName; }
    public void setOwnerName(String ownerName) { this.ownerName = ownerName; }
    public String getOwnerEmail() { return ownerEmail; }
    public void setOwnerEmail(String ownerEmail) { this.ownerEmail = ownerEmail; }
    public String getWorkloadAssociation() { return workloadAssociation; }
    public void setWorkloadAssociation(String workloadAssociation) { this.workloadAssociation = workloadAssociation; }
    public LifecycleState getLifecycleState() { return lifecycleState; }
    public void setLifecycleState(LifecycleState lifecycleState) { this.lifecycleState = lifecycleState; }
    public BigDecimal getRiskScore() { return riskScore; }
    public void setRiskScore(BigDecimal riskScore) { this.riskScore = riskScore; }
    public RiskSeverity getRiskSeverity() { return riskSeverity; }
    public void setRiskSeverity(RiskSeverity riskSeverity) { this.riskSeverity = riskSeverity; }
    public BigDecimal getConfidenceScore() { return confidenceScore; }
    public void setConfidenceScore(BigDecimal confidenceScore) { this.confidenceScore = confidenceScore; }
    public boolean isPresentInLastScan() { return presentInLastScan; }
    public void setPresentInLastScan(boolean presentInLastScan) { this.presentInLastScan = presentInLastScan; }
    public Map<String, Object> getPermissionsMetadata() { return permissionsMetadata; }
    public void setPermissionsMetadata(Map<String, Object> permissionsMetadata) { this.permissionsMetadata = permissionsMetadata; }
    public Map<String, Object> getCredentialMetadata() { return credentialMetadata; }
    public void setCredentialMetadata(Map<String, Object> credentialMetadata) { this.credentialMetadata = credentialMetadata; }
    public Map<String, Object> getActivityMetadata() { return activityMetadata; }
    public void setActivityMetadata(Map<String, Object> activityMetadata) { this.activityMetadata = activityMetadata; }
    public Map<String, Object> getDiscoveryMetadata() { return discoveryMetadata; }
    public void setDiscoveryMetadata(Map<String, Object> discoveryMetadata) { this.discoveryMetadata = discoveryMetadata; }
    public Instant getFirstDiscoveredAt() { return firstDiscoveredAt; }
    public Instant getLastObservedAt() { return lastObservedAt; }
    public void setLastObservedAt(Instant lastObservedAt) { this.lastObservedAt = lastObservedAt; }
    public Instant getLastAssessedAt() { return lastAssessedAt; }
    public void setLastAssessedAt(Instant lastAssessedAt) { this.lastAssessedAt = lastAssessedAt; }
    public Instant getLastReviewedAt() { return lastReviewedAt; }
    public void setLastReviewedAt(Instant lastReviewedAt) { this.lastReviewedAt = lastReviewedAt; }
    public Instant getNextReviewDueAt() { return nextReviewDueAt; }
    public void setNextReviewDueAt(Instant nextReviewDueAt) { this.nextReviewDueAt = nextReviewDueAt; }
}

