package com.nhisentinel.connector;

public interface CloudIdentityDiscoveryConnector {
    CloudProvider provider();
    DiscoveryBatchResult discover(ConnectionValidationRequest connectionConfig);
}

