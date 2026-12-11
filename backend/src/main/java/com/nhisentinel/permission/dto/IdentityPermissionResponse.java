package com.nhisentinel.permission.dto;

import com.nhisentinel.permission.entity.IdentityPermission;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record IdentityPermissionResponse(
        UUID id,
        UUID identityId,
        String policyName,
        String policyArn,
        String policyType,
        boolean hasWildcardAction,
        boolean hasWildcardResource,
        boolean isAdministrative,
        boolean hasIamModification,
        boolean broadTrustPolicy,
        List<String> externalPrincipals,
        boolean effectivePermissionsComplete,
        String analysisNotes,
        Instant analyzedAt
) {
    public static IdentityPermissionResponse from(IdentityPermission p) {
        return new IdentityPermissionResponse(
                p.getId(),
                p.getIdentityId(),
                p.getPolicyName(),
                p.getPolicyArn(),
                p.getPolicyType(),
                p.isHasWildcardAction(),
                p.isHasWildcardResource(),
                p.isAdministrative(),
                p.isHasIamModification(),
                p.isBroadTrustPolicy(),
                p.getExternalPrincipals(),
                p.isEffectivePermissionsComplete(),
                p.getAnalysisNotes(),
                p.getAnalyzedAt()
        );
    }
}

