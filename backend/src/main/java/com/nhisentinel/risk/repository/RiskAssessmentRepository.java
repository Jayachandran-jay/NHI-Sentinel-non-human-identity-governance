package com.nhisentinel.risk.repository;

import com.nhisentinel.risk.entity.RiskAssessment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface RiskAssessmentRepository extends JpaRepository<RiskAssessment, UUID> {
    Optional<RiskAssessment> findFirstByOrganizationIdAndIdentityIdOrderByAssessedAtDesc(UUID organizationId, UUID identityId);
    Page<RiskAssessment> findByOrganizationIdOrderByAssessedAtDesc(UUID organizationId, Pageable pageable);
}

