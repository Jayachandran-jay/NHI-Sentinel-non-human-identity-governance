package com.nhisentinel.common.api;

import java.time.Instant;
import java.util.Map;

public record ApiError(
        Instant timestamp,
        int status,
        String error,
        String code,
        String message,
        String path,
        Map<String, String> validationErrors
) {
    public static ApiError of(int status, String error, String code, String message, String path) {
        return new ApiError(Instant.now(), status, error, code, message, path, null);
    }

    public static ApiError withValidation(int status, String error, String code, String message, String path,
                                          Map<String, String> validationErrors) {
        return new ApiError(Instant.now(), status, error, code, message, path, validationErrors);
    }
}

