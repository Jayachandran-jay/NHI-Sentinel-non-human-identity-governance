package com.nhisentinel.cloudaccount.dto;

import com.nhisentinel.cloudaccount.entity.ConnectionStatus;

import java.time.Instant;
import java.util.UUID;

public record ConnectionValidationResponse(
        UUID cloudAccountId,
        boolean valid,
        ConnectionStatus connectionStatus,
        String verifiedAccountId,
        String callerArn,
        String errorCode,
        String message,
        Instant validatedAt
) {}

