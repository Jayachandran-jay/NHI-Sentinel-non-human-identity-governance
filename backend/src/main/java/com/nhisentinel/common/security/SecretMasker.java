package com.nhisentinel.common.security;

public final class SecretMasker {

    private SecretMasker() {
    }

    public static String maskExternalId(String externalId) {
        if (externalId == null || externalId.length() <= 6) {
            return "****";
        }
        return externalId.substring(0, 3) + "****" + externalId.substring(externalId.length() - 3);
    }
}

