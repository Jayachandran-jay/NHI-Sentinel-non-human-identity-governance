package com.nhisentinel.auth.dto;

public record AuthResponse(
        String accessToken,
        String tokenType,
        UserProfileResponse user
) {}

