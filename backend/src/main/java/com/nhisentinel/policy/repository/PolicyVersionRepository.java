package com.nhisentinel.policy.repository;

import com.nhisentinel.policy.entity.PolicyVersion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface PolicyVersionRepository extends JpaRepository<PolicyVersion, UUID> {
    List<PolicyVersion> findByOrganizationIdAndPolicyIdOrderByVersionNumberDesc(UUID organizationId, UUID policyId);
}

