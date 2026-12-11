package com.nhisentinel.inventory.dto;

import com.nhisentinel.cloudaccount.entity.EnvironmentType;
import com.nhisentinel.connector.CloudProvider;
import com.nhisentinel.inventory.entity.IdentityType;
import com.nhisentinel.inventory.entity.LifecycleState;
import com.nhisentinel.inventory.entity.NhiIdentity;
import com.nhisentinel.inventory.entity.RiskSeverity;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record NhiIdentityResponse(
        UUID id,
        UUID organizationId,
        UUID cloudAccountId,
        CloudProvider provider,
        String nativeIdentityId,
        IdentityType identityType,
        String displayName,
        EnvironmentType environment,
        String ownerName,
        String ownerEmail,
        String workloadAssociation,
        LifecycleState lifecycleState,
        BigDecimal riskScore,
        RiskSeverity riskSeverity,
        BigDecimal confidenceScore,
        boolean presentInLastScan,
        Map<String, Object> permissionsMetadata,
        Map<String, Object> credentialMetadata,
        Map<String, Object> activityMetadata,
        Map<String, Object> discoveryMetadata,
        Instant firstDiscoveredAt,
        Instant lastObservedAt,
        Instant lastAssessedAt
) {
    public static NhiIdentityResponse from(NhiIdentity entity) {
        return new NhiIdentityResponse(
                entity.getId(),
                entity.getOrganizationId(),
                entity.getCloudAccountId(),
                entity.getProvider(),
                entity.getNativeIdentityId(),
                entity.getIdentityType(),
                entity.getDisplayName(),
                entity.getEnvironment(),
                entity.getOwnerName(),
                entity.getOwnerEmail(),
                entity.getWorkloadAssociation(),
                entity.getLifecycleState(),
                entity.getRiskScore(),
                entity.getRiskSeverity(),
                entity.getConfidenceScore(),
                entity.isPresentInLastScan(),
                entity.getPermissionsMetadata(),
                entity.getCredentialMetadata(),
                entity.getActivityMetadata(),
                entity.getDiscoveryMetadata(),
                entity.getFirstDiscoveredAt(),
                entity.getLastObservedAt(),
                entity.getLastAssessedAt()
        );
    }
}

