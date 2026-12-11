package com.nhisentinel.cloudaccount.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "scan_jobs")
public class ScanJob {

    @Id
    private UUID id;

    @Column(name = "organization_id", nullable = false)
    private UUID organizationId;

    @Column(name = "cloud_account_id", nullable = false)
    private UUID cloudAccountId;

    @Column(nullable = false, length = 32)
    private String status;

    @Column(name = "scan_type", nullable = false, length = 40)
    private String scanType;

    @Column(name = "discovered_count", nullable = false)
    private int discoveredCount = 0;

    @Column(name = "partial_scan", nullable = false)
    private boolean partialScan = false;

    @Column(name = "error_summary")
    private String errorSummary;

    @Column(name = "triggered_by_user_id")
    private UUID triggeredByUserId;

    @Column(name = "started_at", nullable = false, updatable = false)
    private Instant startedAt;

    @Column(name = "completed_at")
    private Instant completedAt;

    @PrePersist
    void prePersist() {
        if (id == null) id = UUID.randomUUID();
        if (startedAt == null) startedAt = Instant.now();
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public UUID getOrganizationId() { return organizationId; }
    public void setOrganizationId(UUID organizationId) { this.organizationId = organizationId; }
    public UUID getCloudAccountId() { return cloudAccountId; }
    public void setCloudAccountId(UUID cloudAccountId) { this.cloudAccountId = cloudAccountId; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getScanType() { return scanType; }
    public void setScanType(String scanType) { this.scanType = scanType; }
    public int getDiscoveredCount() { return discoveredCount; }
    public void setDiscoveredCount(int discoveredCount) { this.discoveredCount = discoveredCount; }
    public boolean isPartialScan() { return partialScan; }
    public void setPartialScan(boolean partialScan) { this.partialScan = partialScan; }
    public String getErrorSummary() { return errorSummary; }
    public void setErrorSummary(String errorSummary) { this.errorSummary = errorSummary; }
    public UUID getTriggeredByUserId() { return triggeredByUserId; }
    public void setTriggeredByUserId(UUID triggeredByUserId) { this.triggeredByUserId = triggeredByUserId; }
    public Instant getStartedAt() { return startedAt; }
    public Instant getCompletedAt() { return completedAt; }
    public void setCompletedAt(Instant completedAt) { this.completedAt = completedAt; }
}

