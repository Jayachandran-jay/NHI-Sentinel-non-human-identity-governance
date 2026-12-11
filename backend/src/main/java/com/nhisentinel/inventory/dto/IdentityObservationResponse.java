package com.nhisentinel.inventory.dto;

import com.nhisentinel.inventory.entity.IdentityObservation;
import com.nhisentinel.inventory.entity.IdentityType;
import com.nhisentinel.inventory.entity.LifecycleState;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record IdentityObservationResponse(
        UUID id,
        UUID identityId,
        UUID scanJobId,
        IdentityType identityType,
        String displayName,
        LifecycleState lifecycleState,
        boolean presentInScan,
        Map<String, Object> snapshot,
        Instant observedAt
) {
    public static IdentityObservationResponse from(IdentityObservation obs) {
        return new IdentityObservationResponse(
                obs.getId(),
                obs.getIdentityId(),
                obs.getScanJobId(),
                obs.getIdentityType(),
                obs.getDisplayName(),
                obs.getLifecycleState(),
                obs.isPresentInScan(),
                obs.getSnapshot(),
                obs.getObservedAt()
        );
    }
}

