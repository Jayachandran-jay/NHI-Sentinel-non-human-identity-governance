package com.nhisentinel.cloudaccount.repository;

import com.nhisentinel.cloudaccount.entity.ScanJob;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface ScanJobRepository extends JpaRepository<ScanJob, UUID> {
    Page<ScanJob> findByCloudAccountIdAndOrganizationIdOrderByStartedAtDesc(UUID cloudAccountId, UUID organizationId, Pageable pageable);
    Page<ScanJob> findByOrganizationIdOrderByStartedAtDesc(UUID organizationId, Pageable pageable);
    boolean existsByCloudAccountIdAndOrganizationIdAndStatus(UUID cloudAccountId, UUID organizationId, String status);
    long countByOrganizationId(UUID organizationId);
}
