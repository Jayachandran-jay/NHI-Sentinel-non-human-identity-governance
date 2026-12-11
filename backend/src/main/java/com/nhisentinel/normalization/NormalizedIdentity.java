package com.nhisentinel.normalization;

import com.nhisentinel.cloudaccount.entity.EnvironmentType;
import com.nhisentinel.connector.CloudProvider;
import com.nhisentinel.inventory.entity.IdentityType;

import java.util.Map;

public record NormalizedIdentity(
        CloudProvider provider,
        String nativeIdentityId,
        IdentityType identityType,
        String displayName,
        EnvironmentType environment,
        Map<String, Object> permissionsMetadata,
        Map<String, Object> credentialMetadata,
        Map<String, Object> activityMetadata,
        Map<String, Object> discoveryMetadata
) {}

