package com.nhisentinel.activity.service;

import com.nhisentinel.activity.entity.ActivityRecord;
import com.nhisentinel.activity.repository.ActivityRecordRepository;
import com.nhisentinel.common.api.PageResponse;
import com.nhisentinel.common.security.TenantContext;
import com.nhisentinel.inventory.entity.NhiIdentity;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
public class ActivityAnalysisService {

    private static final int INACTIVITY_THRESHOLD_DAYS = 90;

    private final ActivityRecordRepository activityRepository;

    public ActivityAnalysisService(ActivityRecordRepository activityRepository) {
        this.activityRepository = activityRepository;
    }

    @Transactional
    @SuppressWarnings("unchecked")
    public ActivityRecord analyzeIdentity(NhiIdentity identity) {
        UUID orgId = identity.getOrganizationId();
        UUID identityId = identity.getId();
        activityRepository.deleteByOrganizationIdAndIdentityId(orgId, identityId);

        List<Instant> observedTimestamps = new ArrayList<>();
        Map<String, Object> activityMeta = identity.getActivityMetadata();
        if (activityMeta != null) {
            addIfValid(observedTimestamps, activityMeta.get("passwordLastUsed"));
            addIfValid(observedTimestamps, activityMeta.get("roleLastUsedDate"));
        }

        Map<String, Object> credMeta = identity.getCredentialMetadata();
        if (credMeta != null && credMeta.get("accessKeys") instanceof List<?> keys) {
            for (Object item : keys) {
                if (item instanceof Map<?, ?> map) {
                    addIfValid(observedTimestamps, map.get("lastUsedDate"));
                }
            }
        }

        ActivityRecord record = new ActivityRecord();
        record.setOrganizationId(orgId);
        record.setIdentityId(identityId);
        record.setTelemetrySource("AWS_IAM_LAST_USED");

        if (observedTimestamps.isEmpty()) {
            // Missing telemetry MUST be classified as INSUFFICIENT_EVIDENCE, never confirmed inactivity
            record.setTelemetryAvailable(false);
            record.setInactivityCandidate(false);
            record.setTelemetryStatus("INSUFFICIENT_EVIDENCE");
            record.setEventCount(0);
            record.setSummary(Map.of(
                    "reason", "No CloudTrail or IAM last-used telemetry available for this identity",
                    "classification", "INSUFFICIENT_EVIDENCE"
            ));
        } else {
            Instant latest = observedTimestamps.stream().max(Comparator.naturalOrder()).orElseThrow();
            int daysSince = (int) Math.max(0, ChronoUnit.DAYS.between(latest, Instant.now()));
            boolean inactiveCandidate = daysSince >= INACTIVITY_THRESHOLD_DAYS;

            record.setTelemetryAvailable(true);
            record.setLastActivityAt(latest);
            record.setDaysSinceLastActivity(daysSince);
            record.setEventCount(observedTimestamps.size());
            record.setInactivityCandidate(inactiveCandidate);
            record.setTelemetryStatus(inactiveCandidate ? "INACTIVE_CANDIDATE" : "ACTIVE");
            record.setSummary(Map.of(
                    "latestActivityAt", latest.toString(),
                    "daysSinceLastActivity", daysSince,
                    "thresholdDays", INACTIVITY_THRESHOLD_DAYS
            ));
        }

        return activityRepository.save(record);
    }

    @Transactional(readOnly = true)
    public List<ActivityRecord> getActivityForIdentity(UUID identityId) {
        UUID orgId = TenantContext.requireOrganizationId();
        return activityRepository.findByOrganizationIdAndIdentityIdOrderByAnalyzedAtDesc(orgId, identityId);
    }

    @Transactional(readOnly = true)
    public PageResponse<ActivityRecord> listAllActivity(int page, int size) {
        UUID orgId = TenantContext.requireOrganizationId();
        int clampedSize = Math.min(Math.max(size, 1), 100);
        return PageResponse.from(
                activityRepository.findByOrganizationIdOrderByAnalyzedAtDesc(
                        orgId, PageRequest.of(Math.max(page, 0), clampedSize)
                )
        );
    }

    private void addIfValid(List<Instant> list, Object value) {
        if (value == null) return;
        try {
            list.add(Instant.parse(String.valueOf(value)));
        } catch (Exception ignored) {
            // Ignore malformed date
        }
    }
}

