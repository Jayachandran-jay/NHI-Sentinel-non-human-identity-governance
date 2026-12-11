package com.nhisentinel.ownership.dto;

import com.nhisentinel.ownership.entity.OwnershipRecord;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record OwnershipRecordResponse(
        UUID id,
        UUID identityId,
        String ownershipType,
        String resolutionSource,
        String ownerName,
        String ownerEmail,
        BigDecimal confidenceScore,
        UUID verifiedByUserId,
        Instant verifiedAt,
        Map<String, Object> evidence,
        Instant updatedAt
) {
    public static OwnershipRecordResponse from(OwnershipRecord r) {
        return new OwnershipRecordResponse(
                r.getId(),
                r.getIdentityId(),
                r.getOwnershipType(),
                r.getResolutionSource(),
                r.getOwnerName(),
                r.getOwnerEmail(),
                r.getConfidenceScore(),
                r.getVerifiedByUserId(),
                r.getVerifiedAt(),
                r.getEvidence(),
                r.getUpdatedAt()
        );
    }
}

