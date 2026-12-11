package com.nhisentinel.cloudaccount.repository;

import com.nhisentinel.cloudaccount.entity.CloudConnection;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface CloudConnectionRepository extends JpaRepository<CloudConnection, UUID> {
    Optional<CloudConnection> findByCloudAccountIdAndOrganizationId(UUID cloudAccountId, UUID organizationId);
}

