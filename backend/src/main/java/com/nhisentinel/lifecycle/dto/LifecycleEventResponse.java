package com.nhisentinel.lifecycle.dto;

import com.nhisentinel.inventory.entity.LifecycleState;
import com.nhisentinel.lifecycle.entity.LifecycleEvent;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record LifecycleEventResponse(
        UUID id,
        UUID identityId,
        LifecycleState fromState,
        LifecycleState toState,
        String triggerReason,
        UUID actorUserId,
        String actorEmail,
        Map<String, Object> metadata,
        Instant createdAt
) {
    public static LifecycleEventResponse from(LifecycleEvent e) {
        return new LifecycleEventResponse(
                e.getId(),
                e.getIdentityId(),
                e.getFromState(),
                e.getToState(),
                e.getTriggerReason(),
                e.getActorUserId(),
                e.getActorEmail(),
                e.getMetadata(),
                e.getCreatedAt()
        );
    }
}

