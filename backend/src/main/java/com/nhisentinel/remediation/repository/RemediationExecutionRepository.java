package com.nhisentinel.remediation.repository;

import com.nhisentinel.remediation.entity.RemediationExecution;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RemediationExecutionRepository extends JpaRepository<RemediationExecution, UUID> {
    List<RemediationExecution> findByOrganizationIdAndRemediationPlanIdOrderByExecutedAtDesc(UUID organizationId, UUID remediationPlanId);
    Optional<RemediationExecution> findByIdempotencyKey(String idempotencyKey);
}

