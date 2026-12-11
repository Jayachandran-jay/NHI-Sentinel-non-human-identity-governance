package com.nhisentinel.remediation.dto;

import jakarta.validation.constraints.Size;

public record ExecuteRemediationRequest(
        @Size(max = 128)
        String idempotencyKey,

        Boolean confirmDecommission
) {}

