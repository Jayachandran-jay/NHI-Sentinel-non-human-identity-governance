package com.nhisentinel.auth.dto;

import java.util.UUID;

public record UserProfileResponse(
        UUID userId,
        String email,
        String fullName,
        UUID organizationId,
        String organizationName,
        String role
) {}

