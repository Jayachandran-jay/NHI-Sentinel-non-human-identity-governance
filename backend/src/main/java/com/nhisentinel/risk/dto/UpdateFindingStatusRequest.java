package com.nhisentinel.risk.dto;

import com.nhisentinel.risk.entity.FindingStatus;
import jakarta.validation.constraints.NotNull;

public record UpdateFindingStatusRequest(
        @NotNull(message = "Finding status is required")
        FindingStatus status
) {}

