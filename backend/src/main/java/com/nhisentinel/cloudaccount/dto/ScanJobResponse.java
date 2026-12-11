package com.nhisentinel.cloudaccount.dto;

import com.nhisentinel.cloudaccount.entity.ScanJob;

import java.time.Instant;
import java.util.UUID;

public record ScanJobResponse(
        UUID id,
        UUID cloudAccountId,
        String status,
        String scanType,
        int discoveredCount,
        boolean partialScan,
        String errorSummary,
        Instant startedAt,
        Instant completedAt
) {
    public static ScanJobResponse from(ScanJob job) {
        return new ScanJobResponse(
                job.getId(),
                job.getCloudAccountId(),
                job.getStatus(),
                job.getScanType(),
                job.getDiscoveredCount(),
                job.isPartialScan(),
                job.getErrorSummary(),
                job.getStartedAt(),
                job.getCompletedAt()
        );
    }
}

