package com.nhisentinel.inventory.repository;

import com.nhisentinel.inventory.entity.IdentityObservation;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface IdentityObservationRepository extends JpaRepository<IdentityObservation, UUID> {
    Page<IdentityObservation> findByOrganizationIdAndIdentityIdOrderByObservedAtDesc(
            UUID organizationId, UUID identityId, Pageable pageable);
}

