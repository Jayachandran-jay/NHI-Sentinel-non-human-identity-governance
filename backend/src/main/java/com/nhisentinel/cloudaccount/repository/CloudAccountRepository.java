package com.nhisentinel.cloudaccount.repository;

import com.nhisentinel.cloudaccount.entity.CloudAccount;
import com.nhisentinel.cloudaccount.entity.ConnectionStatus;
import com.nhisentinel.connector.CloudProvider;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface CloudAccountRepository extends JpaRepository<CloudAccount, UUID> {
    Page<CloudAccount> findByOrganizationIdOrderByCreatedAtDesc(UUID organizationId, Pageable pageable);
    Optional<CloudAccount> findByIdAndOrganizationId(UUID id, UUID organizationId);
    boolean existsByOrganizationIdAndProviderAndAccountIdentifier(UUID organizationId, CloudProvider provider, String accountIdentifier);
    long countByOrganizationId(UUID organizationId);
    long countByOrganizationIdAndConnectionStatus(UUID organizationId, ConnectionStatus status);
}

