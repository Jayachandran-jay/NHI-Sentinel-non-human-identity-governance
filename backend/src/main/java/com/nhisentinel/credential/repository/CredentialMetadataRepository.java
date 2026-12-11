package com.nhisentinel.credential.repository;

import com.nhisentinel.credential.entity.CredentialMetadata;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.UUID;

public interface CredentialMetadataRepository extends JpaRepository<CredentialMetadata, UUID> {
    List<CredentialMetadata> findByOrganizationIdAndIdentityId(UUID organizationId, UUID identityId);
    Page<CredentialMetadata> findByOrganizationIdOrderByAnalyzedAtDesc(UUID organizationId, Pageable pageable);
    void deleteByOrganizationIdAndIdentityId(UUID organizationId, UUID identityId);

    @Query("""
            SELECT COUNT(DISTINCT c.identityId) FROM CredentialMetadata c
            WHERE c.organizationId = :organizationId AND c.rotationCompliant = false
            """)
    long countDistinctNonCompliantIdentities(UUID organizationId);
}

