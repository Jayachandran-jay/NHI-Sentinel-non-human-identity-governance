package com.nhisentinel.ownership.repository;

import com.nhisentinel.ownership.entity.WorkloadAssociation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface WorkloadAssociationRepository extends JpaRepository<WorkloadAssociation, UUID> {
    List<WorkloadAssociation> findByOrganizationIdAndIdentityId(UUID organizationId, UUID identityId);
    void deleteByOrganizationIdAndIdentityId(UUID organizationId, UUID identityId);
}

