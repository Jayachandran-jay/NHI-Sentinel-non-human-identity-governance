package com.nhisentinel.activity.repository;

import com.nhisentinel.activity.entity.ActivityRecord;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface ActivityRecordRepository extends JpaRepository<ActivityRecord, UUID> {
    List<ActivityRecord> findByOrganizationIdAndIdentityIdOrderByAnalyzedAtDesc(UUID organizationId, UUID identityId);
    Page<ActivityRecord> findByOrganizationIdOrderByAnalyzedAtDesc(UUID organizationId, Pageable pageable);
    void deleteByOrganizationIdAndIdentityId(UUID organizationId, UUID identityId);
}

