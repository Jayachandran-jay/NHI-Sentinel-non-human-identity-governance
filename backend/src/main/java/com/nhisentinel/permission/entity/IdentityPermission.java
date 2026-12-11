package com.nhisentinel.permission.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "identity_permissions")
public class IdentityPermission {

    @Id
    private UUID id;

    @Column(name = "organization_id", nullable = false)
    private UUID organizationId;

    @Column(name = "identity_id", nullable = false)
    private UUID identityId;

    @Column(name = "policy_name", nullable = false, length = 255)
    private String policyName;

    @Column(name = "policy_arn", length = 512)
    private String policyArn;

    @Column(name = "policy_type", nullable = false, length = 32)
    private String policyType;

    @Column(name = "has_wildcard_action", nullable = false)
    private boolean hasWildcardAction;

    @Column(name = "has_wildcard_resource", nullable = false)
    private boolean hasWildcardResource;

    @Column(name = "is_administrative", nullable = false)
    private boolean isAdministrative;

    @Column(name = "has_iam_modification", nullable = false)
    private boolean hasIamModification;

    @Column(name = "broad_trust_policy", nullable = false)
    private boolean broadTrustPolicy;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "external_principals", columnDefinition = "jsonb", nullable = false)
    private List<String> externalPrincipals = List.of();

    @Column(name = "effective_permissions_complete", nullable = false)
    private boolean effectivePermissionsComplete;

    @Column(name = "analysis_notes")
    private String analysisNotes;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "policy_document", columnDefinition = "jsonb", nullable = false)
    private Map<String, Object> policyDocument = Map.of();

    @Column(name = "analyzed_at", nullable = false)
    private Instant analyzedAt;

    @PrePersist
    void prePersist() {
        if (id == null) id = UUID.randomUUID();
        if (analyzedAt == null) analyzedAt = Instant.now();
        if (externalPrincipals == null) externalPrincipals = List.of();
        if (policyDocument == null) policyDocument = Map.of();
    }

    public UUID getId() { return id; }
    public UUID getOrganizationId() { return organizationId; }
    public void setOrganizationId(UUID organizationId) { this.organizationId = organizationId; }
    public UUID getIdentityId() { return identityId; }
    public void setIdentityId(UUID identityId) { this.identityId = identityId; }
    public String getPolicyName() { return policyName; }
    public void setPolicyName(String policyName) { this.policyName = policyName; }
    public String getPolicyArn() { return policyArn; }
    public void setPolicyArn(String policyArn) { this.policyArn = policyArn; }
    public String getPolicyType() { return policyType; }
    public void setPolicyType(String policyType) { this.policyType = policyType; }
    public boolean isHasWildcardAction() { return hasWildcardAction; }
    public void setHasWildcardAction(boolean hasWildcardAction) { this.hasWildcardAction = hasWildcardAction; }
    public boolean isHasWildcardResource() { return hasWildcardResource; }
    public void setHasWildcardResource(boolean hasWildcardResource) { this.hasWildcardResource = hasWildcardResource; }
    public boolean isAdministrative() { return isAdministrative; }
    public void setAdministrative(boolean administrative) { isAdministrative = administrative; }
    public boolean isHasIamModification() { return hasIamModification; }
    public void setHasIamModification(boolean hasIamModification) { this.hasIamModification = hasIamModification; }
    public boolean isBroadTrustPolicy() { return broadTrustPolicy; }
    public void setBroadTrustPolicy(boolean broadTrustPolicy) { this.broadTrustPolicy = broadTrustPolicy; }
    public List<String> getExternalPrincipals() { return externalPrincipals; }
    public void setExternalPrincipals(List<String> externalPrincipals) { this.externalPrincipals = externalPrincipals; }
    public boolean isEffectivePermissionsComplete() { return effectivePermissionsComplete; }
    public void setEffectivePermissionsComplete(boolean effectivePermissionsComplete) { this.effectivePermissionsComplete = effectivePermissionsComplete; }
    public String getAnalysisNotes() { return analysisNotes; }
    public void setAnalysisNotes(String analysisNotes) { this.analysisNotes = analysisNotes; }
    public Map<String, Object> getPolicyDocument() { return policyDocument; }
    public void setPolicyDocument(Map<String, Object> policyDocument) { this.policyDocument = policyDocument; }
    public Instant getAnalyzedAt() { return analyzedAt; }
}

