package com.nhisentinel.connector;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public record DiscoveredIdentityRecord(
        CloudProvider provider,
        String nativeIdentityId,
        String rawType,
        String displayName,
        String arn,
        String path,
        Instant createdAt,
        String trustPolicyDocument,
        List<Map<String, String>> attachedPolicies,
        List<Map<String, String>> inlinePolicies,
        List<Map<String, Object>> accessKeys,
        List<String> instanceProfiles,
        Map<String, String> tags,
        Map<String, Object> extraMetadata
) {}

