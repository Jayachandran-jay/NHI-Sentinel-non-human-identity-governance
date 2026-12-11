package com.nhisentinel.organization.repository;

import com.nhisentinel.organization.entity.OrganizationMembership;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.Optional;
import java.util.UUID;

public interface OrganizationMembershipRepository extends JpaRepository<OrganizationMembership, UUID> {

    @Query("""
            SELECT m FROM OrganizationMembership m
            JOIN FETCH m.organization
            JOIN FETCH m.user
            WHERE m.user.id = :userId
            ORDER BY m.createdAt ASC
            """)
    Optional<OrganizationMembership> findFirstByUserIdWithDetails(UUID userId);

    @Query("""
            SELECT m FROM OrganizationMembership m
            JOIN FETCH m.organization
            JOIN FETCH m.user
            WHERE m.user.id = :userId AND m.organization.id = :organizationId
            """)
    Optional<OrganizationMembership> findByUserIdAndOrganizationIdWithDetails(UUID userId, UUID organizationId);
}

