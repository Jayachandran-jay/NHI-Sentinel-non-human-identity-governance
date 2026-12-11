package com.nhisentinel.policy.repository;

import com.nhisentinel.policy.entity.Policy;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PolicyRepository extends JpaRepository<Policy, UUID> {
    List<Policy> findByOrganizationIdOrderByCategoryAscNameAsc(UUID organizationId);
    Optional<Policy> findByIdAndOrganizationId(UUID id, UUID organizationId);
    boolean existsByOrganizationIdAndPolicyKey(UUID organizationId, String policyKey);
}

