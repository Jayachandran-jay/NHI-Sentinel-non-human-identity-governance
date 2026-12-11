package com.nhisentinel.credential.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Entity
@Table(name = "credentials_metadata")
public class CredentialMetadata {

    @Id
    private UUID id;

    @Column(name = "organization_id", nullable = false)
    private UUID organizationId;

    @Column(name = "identity_id", nullable = false)
    private UUID identityId;

    @Column(name = "credential_type", nullable = false, length = 40)
    private String credentialType;

    @Column(name = "credential_identifier", nullable = false, length = 128)
    private String credentialIdentifier;

    @Column(nullable = false, length = 32)
    private String status;

    @Column(name = "created_at_provider")
    private Instant createdAtProvider;

    @Column(name = "last_used_at")
    private Instant lastUsedAt;

    @Column(name = "expires_at")
    private Instant expiresAt;

    @Column(name = "age_days", nullable = false)
    private int ageDays;

    @Column(name = "rotation_compliant", nullable = false)
    private boolean rotationCompliant = true;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb", nullable = false)
    private List<String> anomalies = List.of();

    @Column(name = "analyzed_at", nullable = false)
    private Instant analyzedAt;

    @PrePersist
    void prePersist() {
        if (id == null) id = UUID.randomUUID();
        if (analyzedAt == null) analyzedAt = Instant.now();
        if (anomalies == null) anomalies = List.of();
    }

    public UUID getId() { return id; }
    public UUID getOrganizationId() { return organizationId; }
    public void setOrganizationId(UUID organizationId) { this.organizationId = organizationId; }
    public UUID getIdentityId() { return identityId; }
    public void setIdentityId(UUID identityId) { this.identityId = identityId; }
    public String getCredentialType() { return credentialType; }
    public void setCredentialType(String credentialType) { this.credentialType = credentialType; }
    public String getCredentialIdentifier() { return credentialIdentifier; }
    public void setCredentialIdentifier(String credentialIdentifier) { this.credentialIdentifier = credentialIdentifier; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Instant getCreatedAtProvider() { return createdAtProvider; }
    public void setCreatedAtProvider(Instant createdAtProvider) { this.createdAtProvider = createdAtProvider; }
    public Instant getLastUsedAt() { return lastUsedAt; }
    public void setLastUsedAt(Instant lastUsedAt) { this.lastUsedAt = lastUsedAt; }
    public Instant getExpiresAt() { return expiresAt; }
    public void setExpiresAt(Instant expiresAt) { this.expiresAt = expiresAt; }
    public int getAgeDays() { return ageDays; }
    public void setAgeDays(int ageDays) { this.ageDays = ageDays; }
    public boolean isRotationCompliant() { return rotationCompliant; }
    public void setRotationCompliant(boolean rotationCompliant) { this.rotationCompliant = rotationCompliant; }
    public List<String> getAnomalies() { return anomalies; }
    public void setAnomalies(List<String> anomalies) { this.anomalies = anomalies; }
    public Instant getAnalyzedAt() { return analyzedAt; }
}

