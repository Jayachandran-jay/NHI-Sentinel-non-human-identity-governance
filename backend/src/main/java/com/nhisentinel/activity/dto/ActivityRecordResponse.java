package com.nhisentinel.activity.dto;

import com.nhisentinel.activity.entity.ActivityRecord;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

public record ActivityRecordResponse(
        UUID id,
        UUID identityId,
        String telemetrySource,
        Instant lastActivityAt,
        Integer daysSinceLastActivity,
        int eventCount,
        boolean telemetryAvailable,
        boolean inactivityCandidate,
        String telemetryStatus,
        Map<String, Object> summary,
        Instant analyzedAt
) {
    public static ActivityRecordResponse from(ActivityRecord a) {
        return new ActivityRecordResponse(
                a.getId(),
                a.getIdentityId(),
                a.getTelemetrySource(),
                a.getLastActivityAt(),
                a.getDaysSinceLastActivity(),
                a.getEventCount(),
                a.isTelemetryAvailable(),
                a.isInactivityCandidate(),
                a.getTelemetryStatus(),
                a.getSummary(),
                a.getAnalyzedAt()
        );
    }
}

