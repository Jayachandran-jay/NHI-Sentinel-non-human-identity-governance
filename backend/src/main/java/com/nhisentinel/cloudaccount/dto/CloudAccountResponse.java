package com.nhisentinel.cloudaccount.dto;

import com.nhisentinel.cloudaccount.entity.CloudAccount;
import com.nhisentinel.cloudaccount.entity.CloudConnection;
import com.nhisentinel.cloudaccount.entity.ConnectionStatus;
import com.nhisentinel.cloudaccount.entity.EnvironmentType;
import com.nhisentinel.common.security.SecretMasker;
import com.nhisentinel.connector.CloudProvider;

import java.time.Instant;
import java.util.UUID;

public record CloudAccountResponse(
        UUID id,
        UUID organizationId,
        CloudProvider provider,
        String accountIdentifier,
        String displayName,
        EnvironmentType environment,
        ConnectionStatus connectionStatus,
        Instant lastValidatedAt,
        Instant lastScanAt,
        String authMethod,
        String roleArn,
        String maskedExternalId,
        String region,
        String validationStatus,
        String lastErrorMessage,
        Instant createdAt
) {
    public static CloudAccountResponse from(CloudAccount account, CloudConnection connection) {
        return new CloudAccountResponse(
                account.getId(),
                account.getOrganizationId(),
                account.getProvider(),
                account.getAccountIdentifier(),
                account.getDisplayName(),
                account.getEnvironment(),
                account.getConnectionStatus(),
                account.getLastValidatedAt(),
                account.getLastScanAt(),
                connection != null ? connection.getAuthMethod() : null,
                connection != null ? connection.getRoleArn() : null,
                connection != null ? SecretMasker.maskExternalId(connection.getExternalId()) : null,
                connection != null ? connection.getRegion() : null,
                connection != null ? connection.getValidationStatus() : null,
                connection != null ? connection.getLastErrorMessage() : null,
                account.getCreatedAt()
        );
    }
}

