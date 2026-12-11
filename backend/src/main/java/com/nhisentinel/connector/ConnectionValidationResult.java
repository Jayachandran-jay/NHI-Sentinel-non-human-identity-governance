package com.nhisentinel.connector;

public record ConnectionValidationResult(
        boolean valid,
        String verifiedAccountId,
        String callerArn,
        String errorCode,
        String message
) {
    public static ConnectionValidationResult success(String verifiedAccountId, String callerArn) {
        return new ConnectionValidationResult(
                true,
                verifiedAccountId,
                callerArn,
                null,
                "AWS STS AssumeRole and GetCallerIdentity verified for account " + verifiedAccountId
        );
    }

    public static ConnectionValidationResult failure(String errorCode, String message) {
        return new ConnectionValidationResult(false, null, null, errorCode, message);
    }
}

