package com.nhisentinel.common.security;

import java.util.UUID;

public final class TenantContext {

    public record PrincipalInfo(
            UUID userId,
            String email,
            String fullName,
            UUID organizationId,
            String organizationName,
            String role
    ) {}

    private static final ThreadLocal<PrincipalInfo> CURRENT = new ThreadLocal<>();

    private TenantContext() {
    }

    public static void set(PrincipalInfo principal) {
        CURRENT.set(principal);
    }

    public static PrincipalInfo get() {
        return CURRENT.get();
    }

    public static PrincipalInfo require() {
        PrincipalInfo info = CURRENT.get();
        if (info == null) {
            throw new IllegalStateException("TenantContext is not populated");
        }
        return info;
    }

    public static UUID requireOrganizationId() {
        return require().organizationId();
    }

    public static void clear() {
        CURRENT.remove();
    }
}

