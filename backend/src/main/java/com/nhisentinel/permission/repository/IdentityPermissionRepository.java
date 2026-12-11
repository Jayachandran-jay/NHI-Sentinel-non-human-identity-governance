package com.nhisentinel.permission.repository;

import com.nhisentinel.permission.entity.IdentityPermission;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface IdentityPermissionRepository extends JpaRepository<IdentityPermission, UUID> {
    List<IdentityPermission> findByOrganizationIdAndIdentityId(UUID organizationId, UUID identityId);
    Page<IdentityPermission> findByOrganizationIdOrderByAnalyzedAtDesc(UUID organizationId, Pageable pageable);
    void deleteByOrganizationIdAndIdentityId(UUID organizationId, UUID identityId);
}

