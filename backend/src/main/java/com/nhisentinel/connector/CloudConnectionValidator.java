package com.nhisentinel.connector;

public interface CloudConnectionValidator {
    CloudProvider provider();
    ConnectionValidationResult validate(ConnectionValidationRequest request);
}

