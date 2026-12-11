package com.nhisentinel.audit.dto;

import com.nhisentinel.audit.entity.AuditEvent;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record AuditEventResponse(
        UUID id,
        UUID organizationId,
        UUID actorUserId,
        String actorEmail,
        String action,
        String targetType,
        String targetId,
        String outcome,
        Map<String, Object> details,
        Instant createdAt
) {
    public static AuditEventResponse from(AuditEvent event) {
        return new AuditEventResponse(
                event.getId(),
                event.getOrganizationId(),
                event.getActorUserId(),
                event.getActorEmail(),
                event.getAction(),
                event.getTargetType(),
                event.getTargetId(),
                event.getOutcome(),
                event.getDetails(),
                event.getCreatedAt()
        );
    }
}

