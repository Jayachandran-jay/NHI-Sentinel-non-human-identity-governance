package com.nhisentinel.connector;

import java.util.List;

public record DiscoveryBatchResult(
        List<DiscoveredIdentityRecord> identities,
        boolean partial,
        List<String> warnings
) {}

