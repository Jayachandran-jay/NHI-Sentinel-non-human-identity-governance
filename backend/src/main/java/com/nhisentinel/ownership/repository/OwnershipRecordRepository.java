package com.nhisentinel.ownership.repository;

import com.nhisentinel.ownership.entity.OwnershipRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface OwnershipRecordRepository extends JpaRepository<OwnershipRecord, UUID> {
    List<OwnershipRecord> findByOrganizationIdAndIdentityIdOrderByUpdatedAtDesc(UUID organizationId, UUID identityId);
    Optional<OwnershipRecord> findFirstByOrganizationIdAndIdentityIdAndOwnershipType(
            UUID organizationId, UUID identityId, String ownershipType);
    void deleteByOrganizationIdAndIdentityIdAndOwnershipType(
            UUID organizationId, UUID identityId, String ownershipType);
}

