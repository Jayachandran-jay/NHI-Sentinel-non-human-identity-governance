package com.nhisentinel.inventory.service;

import com.nhisentinel.cloudaccount.entity.EnvironmentType;
import com.nhisentinel.common.api.PageResponse;
import com.nhisentinel.common.exception.ResourceNotFoundException;
import com.nhisentinel.common.security.TenantContext;
import com.nhisentinel.connector.CloudProvider;
import com.nhisentinel.inventory.dto.IdentityObservationResponse;
import com.nhisentinel.inventory.dto.NhiIdentityResponse;
import com.nhisentinel.inventory.entity.IdentityType;
import com.nhisentinel.inventory.entity.LifecycleState;
import com.nhisentinel.inventory.entity.NhiIdentity;
import com.nhisentinel.inventory.entity.RiskSeverity;
import com.nhisentinel.inventory.repository.IdentityObservationRepository;
import com.nhisentinel.inventory.repository.NhiIdentityRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class InventoryService {

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "displayName", "identityType", "environment", "lifecycleState", "riskScore", "lastObservedAt", "firstDiscoveredAt"
    );

    private final NhiIdentityRepository identityRepository;
    private final IdentityObservationRepository observationRepository;

    public InventoryService(NhiIdentityRepository identityRepository,
                            IdentityObservationRepository observationRepository) {
        this.identityRepository = identityRepository;
        this.observationRepository = observationRepository;
    }

    @Transactional(readOnly = true)
    public PageResponse<NhiIdentityResponse> listIdentities(
            String search,
            CloudProvider provider,
            IdentityType identityType,
            EnvironmentType environment,
            LifecycleState lifecycleState,
            RiskSeverity riskSeverity,
            String sortBy,
            String sortDir,
            int page,
            int size) {
        UUID orgId = TenantContext.requireOrganizationId();

        Specification<NhiIdentity> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("organizationId"), orgId));

            if (search != null && !search.isBlank()) {
                String pattern = "%" + search.trim().toLowerCase(Locale.ROOT) + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("displayName")), pattern),
                        cb.like(cb.lower(root.get("nativeIdentityId")), pattern)
                ));
            }
            if (provider != null) {
                predicates.add(cb.equal(root.get("provider"), provider));
            }
            if (identityType != null) {
                predicates.add(cb.equal(root.get("identityType"), identityType));
            }
            if (environment != null) {
                predicates.add(cb.equal(root.get("environment"), environment));
            }
            if (lifecycleState != null) {
                predicates.add(cb.equal(root.get("lifecycleState"), lifecycleState));
            }
            if (riskSeverity != null) {
                predicates.add(cb.equal(root.get("riskSeverity"), riskSeverity));
            }

            return cb.and(predicates.toArray(Predicate[]::new));
        };

        String safeSort = ALLOWED_SORT_FIELDS.contains(sortBy) ? sortBy : "lastObservedAt";
        Sort.Direction direction = "asc".equalsIgnoreCase(sortDir) ? Sort.Direction.ASC : Sort.Direction.DESC;
        int clampedSize = Math.min(Math.max(size, 1), 100);

        var result = identityRepository.findAll(
                spec,
                PageRequest.of(Math.max(page, 0), clampedSize, Sort.by(direction, safeSort))
        );
        return PageResponse.from(result.map(NhiIdentityResponse::from));
    }

    @Transactional(readOnly = true)
    public NhiIdentityResponse getIdentity(UUID identityId) {
        UUID orgId = TenantContext.requireOrganizationId();
        NhiIdentity identity = identityRepository.findByIdAndOrganizationId(identityId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Non-human identity not found"));
        return NhiIdentityResponse.from(identity);
    }

    @Transactional(readOnly = true)
    public PageResponse<IdentityObservationResponse> getHistory(UUID identityId, int page, int size) {
        UUID orgId = TenantContext.requireOrganizationId();
        identityRepository.findByIdAndOrganizationId(identityId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Non-human identity not found"));

        int clampedSize = Math.min(Math.max(size, 1), 100);
        var result = observationRepository.findByOrganizationIdAndIdentityIdOrderByObservedAtDesc(
                orgId, identityId, PageRequest.of(Math.max(page, 0), clampedSize)
        );
        return PageResponse.from(result.map(IdentityObservationResponse::from));
    }
}

