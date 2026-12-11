package com.nhisentinel.lifecycle.repository;

import com.nhisentinel.lifecycle.entity.LifecycleEvent;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface LifecycleEventRepository extends JpaRepository<LifecycleEvent, UUID> {
    Page<LifecycleEvent> findByOrganizationIdOrderByCreatedAtDesc(UUID organizationId, Pageable pageable);
    List<LifecycleEvent> findByOrganizationIdAndIdentityIdOrderByCreatedAtDesc(UUID organizationId, UUID identityId);
}

