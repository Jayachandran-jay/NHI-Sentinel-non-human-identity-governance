package com.nhisentinel.risk.repository;

import com.nhisentinel.inventory.entity.RiskSeverity;
import com.nhisentinel.risk.entity.Finding;
import com.nhisentinel.risk.entity.FindingStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FindingRepository extends JpaRepository<Finding, UUID>, JpaSpecificationExecutor<Finding> {
    Optional<Finding> findByIdAndOrganizationId(UUID id, UUID organizationId);
    Optional<Finding> findByOrganizationIdAndIdentityIdAndFindingKey(UUID organizationId, UUID identityId, String findingKey);
    List<Finding> findByOrganizationIdAndIdentityIdOrderByLastDetectedAtDesc(UUID organizationId, UUID identityId);
    long countByOrganizationIdAndStatusAndSeverity(UUID organizationId, FindingStatus status, RiskSeverity severity);
}

