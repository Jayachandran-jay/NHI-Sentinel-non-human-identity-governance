package com.nhisentinel.lifecycle.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record PeriodicReviewRequest(
        @NotBlank(message = "Review decision is required")
        @Pattern(
                regexp = "^(APPROVE_ACTIVE|REQUIRE_REMEDIATION|REQUEST_DECOMMISSION)$",
                message = "Decision must be APPROVE_ACTIVE, REQUIRE_REMEDIATION, or REQUEST_DECOMMISSION"
        )
        String decision,

        @Size(max = 500)
        String notes
) {}

