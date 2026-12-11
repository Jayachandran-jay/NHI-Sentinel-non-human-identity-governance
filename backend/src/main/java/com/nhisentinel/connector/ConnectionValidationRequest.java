package com.nhisentinel.connector;

public record ConnectionValidationRequest(
        String expectedAccountIdentifier,
        String roleArn,
        String externalId,
        String region
) {}

