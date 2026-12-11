package com.nhisentinel.activity.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

@Entity
@Table(name = "activity_records")
public class ActivityRecord {

    @Id
    private UUID id;

    @Column(name = "organization_id", nullable = false)
    private UUID organizationId;

    @Column(name = "identity_id", nullable = false)
    private UUID identityId;

    @Column(name = "telemetry_source", nullable = false, length = 64)
    private String telemetrySource;

    @Column(name = "last_activity_at")
    private Instant lastActivityAt;

    @Column(name = "days_since_last_activity")
    private Integer daysSinceLastActivity;

    @Column(name = "event_count", nullable = false)
    private int eventCount;

    @Column(name = "telemetry_available", nullable = false)
    private boolean telemetryAvailable;

    @Column(name = "inactivity_candidate", nullable = false)
    private boolean inactivityCandidate;

    @Column(name = "telemetry_status", nullable = false, length = 32)
    private String telemetryStatus; // ACTIVE, INACTIVE_CANDIDATE, INSUFFICIENT_EVIDENCE

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb", nullable = false)
    private Map<String, Object> summary = Map.of();

    @Column(name = "analyzed_at", nullable = false)
    private Instant analyzedAt;

    @PrePersist
    void prePersist() {
        if (id == null) id = UUID.randomUUID();
        if (analyzedAt == null) analyzedAt = Instant.now();
        if (summary == null) summary = Map.of();
    }

    public UUID getId() { return id; }
    public UUID getOrganizationId() { return organizationId; }
    public void setOrganizationId(UUID organizationId) { this.organizationId = organizationId; }
    public UUID getIdentityId() { return identityId; }
    public void setIdentityId(UUID identityId) { this.identityId = identityId; }
    public String getTelemetrySource() { return telemetrySource; }
    public void setTelemetrySource(String telemetrySource) { this.telemetrySource = telemetrySource; }
    public Instant getLastActivityAt() { return lastActivityAt; }
    public void setLastActivityAt(Instant lastActivityAt) { this.lastActivityAt = lastActivityAt; }
    public Integer getDaysSinceLastActivity() { return daysSinceLastActivity; }
    public void setDaysSinceLastActivity(Integer daysSinceLastActivity) { this.daysSinceLastActivity = daysSinceLastActivity; }
    public int getEventCount() { return eventCount; }
    public void setEventCount(int eventCount) { this.eventCount = eventCount; }
    public boolean isTelemetryAvailable() { return telemetryAvailable; }
    public void setTelemetryAvailable(boolean telemetryAvailable) { this.telemetryAvailable = telemetryAvailable; }
    public boolean isInactivityCandidate() { return inactivityCandidate; }
    public void setInactivityCandidate(boolean inactivityCandidate) { this.inactivityCandidate = inactivityCandidate; }
    public String getTelemetryStatus() { return telemetryStatus; }
    public void setTelemetryStatus(String telemetryStatus) { this.telemetryStatus = telemetryStatus; }
    public Map<String, Object> getSummary() { return summary; }
    public void setSummary(Map<String, Object> summary) { this.summary = summary; }
    public Instant getAnalyzedAt() { return analyzedAt; }
}

