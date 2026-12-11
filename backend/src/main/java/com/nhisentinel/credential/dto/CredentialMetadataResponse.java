package com.nhisentinel.credential.dto;

import com.nhisentinel.credential.entity.CredentialMetadata;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record CredentialMetadataResponse(
        UUID id,
        UUID identityId,
        String credentialType,
        String credentialIdentifier,
        String status,
        Instant createdAtProvider,
        Instant lastUsedAt,
        Instant expiresAt,
        int ageDays,
        boolean rotationCompliant,
        List<String> anomalies,
        Instant analyzedAt
) {
    public static CredentialMetadataResponse from(CredentialMetadata c) {
        return new CredentialMetadataResponse(
                c.getId(),
                c.getIdentityId(),
                c.getCredentialType(),
                c.getCredentialIdentifier(),
                c.getStatus(),
                c.getCreatedAtProvider(),
                c.getLastUsedAt(),
                c.getExpiresAt(),
                c.getAgeDays(),
                c.isRotationCompliant(),
                c.getAnomalies(),
                c.getAnalyzedAt()
        );
    }
}

