package com.nhisentinel.normalization;

import com.nhisentinel.cloudaccount.entity.EnvironmentType;
import com.nhisentinel.connector.DiscoveredIdentityRecord;
import com.nhisentinel.inventory.entity.IdentityType;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

@Component
public class IdentityNormalizer {

    public NormalizedIdentity normalize(DiscoveredIdentityRecord record, EnvironmentType accountEnvironment) {
        IdentityType type = mapIdentityType(record.rawType());

        Map<String, Object> permissionsMeta = new LinkedHashMap<>();
        permissionsMeta.put("attachedPolicies", record.attachedPolicies());
        permissionsMeta.put("inlinePolicies", record.inlinePolicies());
        if (record.trustPolicyDocument() != null) {
            permissionsMeta.put("trustPolicyDocument", record.trustPolicyDocument());
        }

        Map<String, Object> credentialMeta = new LinkedHashMap<>();
        credentialMeta.put("accessKeys", record.accessKeys());
        credentialMeta.put("accessKeyCount", record.accessKeys().size());

        Map<String, Object> activityMeta = new LinkedHashMap<>();
        if (record.extraMetadata().containsKey("passwordLastUsed")) {
            activityMeta.put("passwordLastUsed", record.extraMetadata().get("passwordLastUsed"));
        }
        if (record.extraMetadata().containsKey("roleLastUsedDate")) {
            activityMeta.put("roleLastUsedDate", record.extraMetadata().get("roleLastUsedDate"));
            activityMeta.put("roleLastUsedRegion", record.extraMetadata().get("roleLastUsedRegion"));
        }

        Map<String, Object> discoveryMeta = new LinkedHashMap<>();
        discoveryMeta.put("arn", record.arn());
        discoveryMeta.put("path", record.path());
        if (record.createdAt() != null) {
            discoveryMeta.put("providerCreatedAt", record.createdAt().toString());
        }
        discoveryMeta.put("instanceProfiles", record.instanceProfiles());
        discoveryMeta.put("tags", record.tags());
        discoveryMeta.put("extra", record.extraMetadata());

        return new NormalizedIdentity(
                record.provider(),
                record.nativeIdentityId(),
                type,
                record.displayName(),
                accountEnvironment,
                permissionsMeta,
                credentialMeta,
                activityMeta,
                discoveryMeta
        );
    }

    private IdentityType mapIdentityType(String rawType) {
        if (rawType == null) return IdentityType.IAM_ROLE;
        return switch (rawType) {
            case "IAM_USER" -> IdentityType.IAM_USER;
            case "SERVICE_LINKED_ROLE" -> IdentityType.SERVICE_LINKED_ROLE;
            case "SERVICE_ACCOUNT" -> IdentityType.SERVICE_ACCOUNT;
            case "MANAGED_IDENTITY" -> IdentityType.MANAGED_IDENTITY;
            default -> IdentityType.IAM_ROLE;
        };
    }
}

