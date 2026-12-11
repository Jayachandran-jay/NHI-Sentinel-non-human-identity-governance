package com.nhisentinel.inventory.repository;

import com.nhisentinel.connector.CloudProvider;
import com.nhisentinel.inventory.entity.IdentityType;
import com.nhisentinel.inventory.entity.NhiIdentity;
import com.nhisentinel.inventory.entity.RiskSeverity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface NhiIdentityRepository extends JpaRepository<NhiIdentity, UUID>, JpaSpecificationExecutor<NhiIdentity> {
    Optional<NhiIdentity> findByIdAndOrganizationId(UUID id, UUID organizationId);
    Optional<NhiIdentity> findByOrganizationIdAndCloudAccountIdAndProviderAndNativeIdentityId(
            UUID organizationId, UUID cloudAccountId, CloudProvider provider, String nativeIdentityId);
    List<NhiIdentity> findByOrganizationIdAndCloudAccountId(UUID organizationId, UUID cloudAccountId);
    long countByOrganizationId(UUID organizationId);
    long countByOrganizationIdAndOwnerNameIsNull(UUID organizationId);
    long countByOrganizationIdAndRiskSeverity(UUID organizationId, RiskSeverity severity);
    long countByOrganizationIdAndRiskSeverityIn(UUID organizationId, Collection<RiskSeverity> severities);
    long countByOrganizationIdAndIdentityType(UUID organizationId, IdentityType identityType);
    long countByOrganizationIdAndNextReviewDueAtBefore(UUID organizationId, Instant now);
}

