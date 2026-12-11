package com.nhisentinel.credential.service;

import com.nhisentinel.common.api.PageResponse;
import com.nhisentinel.common.security.TenantContext;
import com.nhisentinel.credential.entity.CredentialMetadata;
import com.nhisentinel.credential.repository.CredentialMetadataRepository;
import com.nhisentinel.inventory.entity.NhiIdentity;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;

@Service
public class CredentialAnalysisService {

    private static final int ROTATION_THRESHOLD_DAYS = 90;
    private static final int CRITICAL_AGE_DAYS = 180;

    private final CredentialMetadataRepository credentialRepository;

    public CredentialAnalysisService(CredentialMetadataRepository credentialRepository) {
        this.credentialRepository = credentialRepository;
    }

    @Transactional
    @SuppressWarnings("unchecked")
    public List<CredentialMetadata> analyzeIdentity(NhiIdentity identity) {
        UUID orgId = identity.getOrganizationId();
        UUID identityId = identity.getId();
        credentialRepository.deleteByOrganizationIdAndIdentityId(orgId, identityId);

        List<CredentialMetadata> results = new ArrayList<>();
        Map<String, Object> credMeta = identity.getCredentialMetadata();
        if (credMeta == null) return results;

        Object keysObj = credMeta.get("accessKeys");
        if (!(keysObj instanceof List<?> keysList)) {
            return results;
        }

        long activeKeyCount = keysList.stream()
                .filter(k -> k instanceof Map<?, ?> m && "Active".equalsIgnoreCase(String.valueOf(m.get("status"))))
                .count();

        Instant now = Instant.now();
        for (Object item : keysList) {
            if (!(item instanceof Map<?, ?> map)) continue;

            String keyId = String.valueOf(map.get("accessKeyId"));
            String status = map.get("status") != null ? String.valueOf(map.get("status")) : "Unknown";
            Instant createDate = parseInstant(map.get("createDate"));
            Instant lastUsedDate = parseInstant(map.get("lastUsedDate"));

            int ageDays = createDate != null ? (int) Math.max(0, ChronoUnit.DAYS.between(createDate, now)) : 0;
            boolean isActive = "Active".equalsIgnoreCase(status);
            boolean compliant = !isActive || ageDays <= ROTATION_THRESHOLD_DAYS;

            List<String> anomalies = new ArrayList<>();
            if (isActive && ageDays > ROTATION_THRESHOLD_DAYS) {
                anomalies.add("KEY_AGE_EXCEEDS_90_DAYS");
            }
            if (isActive && ageDays > CRITICAL_AGE_DAYS) {
                anomalies.add("KEY_AGE_EXCEEDS_180_DAYS");
            }
            if (isActive && lastUsedDate == null) {
                anomalies.add("ACTIVE_KEY_NEVER_USED");
            }
            if (isActive && activeKeyCount > 1) {
                anomalies.add("MULTIPLE_ACTIVE_ACCESS_KEYS");
            }

            CredentialMetadata entity = new CredentialMetadata();
            entity.setOrganizationId(orgId);
            entity.setIdentityId(identityId);
            entity.setCredentialType("ACCESS_KEY");
            entity.setCredentialIdentifier(keyId);
            entity.setStatus(status);
            entity.setCreatedAtProvider(createDate);
            entity.setLastUsedAt(lastUsedDate);
            entity.setAgeDays(ageDays);
            entity.setRotationCompliant(compliant);
            entity.setAnomalies(anomalies);
            results.add(credentialRepository.save(entity));
        }

        return results;
    }

    @Transactional(readOnly = true)
    public List<CredentialMetadata> getCredentialsForIdentity(UUID identityId) {
        UUID orgId = TenantContext.requireOrganizationId();
        return credentialRepository.findByOrganizationIdAndIdentityId(orgId, identityId);
    }

    @Transactional(readOnly = true)
    public PageResponse<CredentialMetadata> listAllCredentials(int page, int size) {
        UUID orgId = TenantContext.requireOrganizationId();
        int clampedSize = Math.min(Math.max(size, 1), 100);
        return PageResponse.from(
                credentialRepository.findByOrganizationIdOrderByAnalyzedAtDesc(
                        orgId, PageRequest.of(Math.max(page, 0), clampedSize)
                )
        );
    }

    private Instant parseInstant(Object value) {
        if (value == null) return null;
        try {
            return Instant.parse(String.valueOf(value));
        } catch (Exception ignored) {
            return null;
        }
    }
}

