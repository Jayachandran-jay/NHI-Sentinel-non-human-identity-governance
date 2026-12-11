package com.nhisentinel.remediation.repository;

import com.nhisentinel.remediation.entity.RemediationPlan;
import com.nhisentinel.remediation.entity.RemediationPlanStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface RemediationPlanRepository extends JpaRepository<RemediationPlan, UUID> {
    Page<RemediationPlan> findByOrganizationIdOrderByCreatedAtDesc(UUID organizationId, Pageable pageable);
    Page<RemediationPlan> findByOrganizationIdAndStatusOrderByCreatedAtDesc(
            UUID organizationId, RemediationPlanStatus status, Pageable pageable);
    Optional<RemediationPlan> findByIdAndOrganizationId(UUID id, UUID organizationId);
    long countByOrganizationIdAndStatus(UUID organizationId, RemediationPlanStatus status);
}

