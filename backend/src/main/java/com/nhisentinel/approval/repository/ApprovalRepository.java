package com.nhisentinel.approval.repository;

import com.nhisentinel.approval.entity.Approval;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ApprovalRepository extends JpaRepository<Approval, UUID> {
    List<Approval> findByOrganizationIdAndRemediationPlanIdOrderByDecidedAtDesc(UUID organizationId, UUID remediationPlanId);
    Optional<Approval> findFirstByOrganizationIdAndRemediationPlanIdAndDecisionOrderByDecidedAtDesc(
            UUID organizationId, UUID remediationPlanId, String decision);
}

