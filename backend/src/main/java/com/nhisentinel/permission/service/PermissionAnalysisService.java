package com.nhisentinel.permission.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nhisentinel.common.api.PageResponse;
import com.nhisentinel.common.security.TenantContext;
import com.nhisentinel.inventory.entity.NhiIdentity;
import com.nhisentinel.permission.entity.IdentityPermission;
import com.nhisentinel.permission.repository.IdentityPermissionRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class PermissionAnalysisService {

    private static final Pattern AWS_ACCOUNT_ARN_PATTERN = Pattern.compile("arn:aws:iam::(\\d{12}):.*");

    private final IdentityPermissionRepository permissionRepository;
    private final ObjectMapper objectMapper;

    public PermissionAnalysisService(IdentityPermissionRepository permissionRepository, ObjectMapper objectMapper) {
        this.permissionRepository = permissionRepository;
        this.objectMapper = objectMapper;
    }

    @Transactional
    @SuppressWarnings("unchecked")
    public List<IdentityPermission> analyzeIdentity(NhiIdentity identity) {
        UUID orgId = identity.getOrganizationId();
        UUID identityId = identity.getId();
        permissionRepository.deleteByOrganizationIdAndIdentityId(orgId, identityId);

        List<IdentityPermission> results = new ArrayList<>();
        Map<String, Object> permsMeta = identity.getPermissionsMetadata();
        if (permsMeta == null) return results;

        // 1. Attached Managed Policies
        Object attachedObj = permsMeta.get("attachedPolicies");
        if (attachedObj instanceof List<?> attachedList) {
            for (Object item : attachedList) {
                if (item instanceof Map<?, ?> map) {
                    String name = String.valueOf(map.get("policyName"));
                    String arn = map.get("policyArn") != null ? String.valueOf(map.get("policyArn")) : null;

                    IdentityPermission perm = new IdentityPermission();
                    perm.setOrganizationId(orgId);
                    perm.setIdentityId(identityId);
                    perm.setPolicyName(name);
                    perm.setPolicyArn(arn);
                    perm.setPolicyType("MANAGED");

                    boolean isAdmin = "AdministratorAccess".equalsIgnoreCase(name)
                            || (arn != null && arn.endsWith(":policy/AdministratorAccess"));
                    boolean isPowerUser = "PowerUserAccess".equalsIgnoreCase(name);
                    boolean isIamMod = "IAMFullAccess".equalsIgnoreCase(name) || isAdmin;

                    perm.setAdministrative(isAdmin);
                    perm.setHasWildcardAction(isAdmin || isPowerUser);
                    perm.setHasWildcardResource(isAdmin || isPowerUser);
                    perm.setHasIamModification(isIamMod);
                    perm.setEffectivePermissionsComplete(isAdmin);
                    perm.setAnalysisNotes(isAdmin
                            ? "AWS managed AdministratorAccess grants full wildcard (*:*) permissions."
                            : "Managed policy attached; full policy version JSON & SCP boundaries not evaluated.");
                    results.add(permissionRepository.save(perm));
                }
            }
        }

        // 2. Inline Policies
        Object inlineObj = permsMeta.get("inlinePolicies");
        if (inlineObj instanceof List<?> inlineList) {
            for (Object item : inlineList) {
                if (item instanceof Map<?, ?> map) {
                    String name = String.valueOf(map.get("policyName"));
                    IdentityPermission perm = new IdentityPermission();
                    perm.setOrganizationId(orgId);
                    perm.setIdentityId(identityId);
                    perm.setPolicyName(name);
                    perm.setPolicyType("INLINE");

                    Object docObj = map.get("policyDocument");
                    if (docObj instanceof String docStr && !docStr.isBlank()) {
                        analyzePolicyDocumentJson(perm, docStr);
                        perm.setEffectivePermissionsComplete(false);
                        perm.setAnalysisNotes("Inline policy evaluated; SCP and permission boundaries not evaluated.");
                    } else {
                        perm.setEffectivePermissionsComplete(false);
                        perm.setAnalysisNotes("Inline policy name discovered; policy document not fetched (incomplete effective permissions).");
                    }
                    results.add(permissionRepository.save(perm));
                }
            }
        }

        // 3. Trust Policy
        Object trustObj = permsMeta.get("trustPolicyDocument");
        if (trustObj instanceof String trustDoc && !trustDoc.isBlank()) {
            IdentityPermission trustPerm = analyzeTrustPolicy(identity, trustDoc);
            results.add(permissionRepository.save(trustPerm));
        }

        return results;
    }

    @Transactional(readOnly = true)
    public List<IdentityPermission> getPermissionsForIdentity(UUID identityId) {
        UUID orgId = TenantContext.requireOrganizationId();
        return permissionRepository.findByOrganizationIdAndIdentityId(orgId, identityId);
    }

    @Transactional(readOnly = true)
    public PageResponse<IdentityPermission> listAllPermissions(int page, int size) {
        UUID orgId = TenantContext.requireOrganizationId();
        int clampedSize = Math.min(Math.max(size, 1), 100);
        var result = permissionRepository.findByOrganizationIdOrderByAnalyzedAtDesc(
                orgId, PageRequest.of(Math.max(page, 0), clampedSize)
        );
        return PageResponse.from(result);
    }

    private void analyzePolicyDocumentJson(IdentityPermission perm, String json) {
        try {
            JsonNode root = objectMapper.readTree(json);
            JsonNode statements = root.path("Statement");
            if (!statements.isArray()) return;

            for (JsonNode stmt : statements) {
                if (!"Allow".equalsIgnoreCase(stmt.path("Effect").asText())) continue;

                List<String> actions = extractStrings(stmt.get("Action"));
                List<String> resources = extractStrings(stmt.get("Resource"));

                boolean wildcardAction = actions.stream().anyMatch(a -> "*".equals(a) || a.endsWith(":*"));
                boolean wildcardResource = resources.stream().anyMatch("*"::equals);
                boolean iamMod = actions.stream().anyMatch(a ->
                        "*".equals(a) || a.toLowerCase(Locale.ROOT).startsWith("iam:") || "sts:assumerole".equalsIgnoreCase(a));

                if (wildcardAction) perm.setHasWildcardAction(true);
                if (wildcardResource) perm.setHasWildcardResource(true);
                if (iamMod) perm.setHasIamModification(true);
                if (actions.contains("*") && resources.contains("*")) {
                    perm.setAdministrative(true);
                }
            }
        } catch (Exception ignored) {
            perm.setEffectivePermissionsComplete(false);
        }
    }

    private IdentityPermission analyzeTrustPolicy(NhiIdentity identity, String trustJson) {
        IdentityPermission perm = new IdentityPermission();
        perm.setOrganizationId(identity.getOrganizationId());
        perm.setIdentityId(identity.getId());
        perm.setPolicyName("AssumeRoleTrustPolicy");
        perm.setPolicyType("TRUST");
        perm.setEffectivePermissionsComplete(true);

        String ownAccount = extractAccountFromArn(identity.getNativeIdentityId());
        List<String> externalPrincipals = new ArrayList<>();
        boolean broadTrust = false;

        try {
            JsonNode root = objectMapper.readTree(trustJson);
            JsonNode statements = root.path("Statement");
            if (statements.isArray()) {
                for (JsonNode stmt : statements) {
                    if (!"Allow".equalsIgnoreCase(stmt.path("Effect").asText())) continue;
                    JsonNode principal = stmt.path("Principal");
                    boolean hasCondition = stmt.has("Condition") && !stmt.get("Condition").isEmpty();

                    if (principal.isTextual() && "*".equals(principal.asText())) {
                        broadTrust = true;
                        externalPrincipals.add("*");
                    } else if (principal.isObject()) {
                        List<String> awsPrincipals = extractStrings(principal.get("AWS"));
                        for (String p : awsPrincipals) {
                            if ("*".equals(p) && !hasCondition) {
                                broadTrust = true;
                                externalPrincipals.add("*");
                            } else {
                                String principalAccount = extractAccountFromArn(p);
                                if (principalAccount != null && ownAccount != null && !principalAccount.equals(ownAccount)) {
                                    externalPrincipals.add(p);
                                    if (!hasCondition) {
                                        broadTrust = true;
                                    }
                                }
                            }
                        }
                    }
                }
            }
            perm.setBroadTrustPolicy(broadTrust);
            perm.setExternalPrincipals(externalPrincipals);
            perm.setAnalysisNotes(broadTrust
                    ? "Broad trust policy allows wildcard or unconditioned external AWS principal."
                    : (externalPrincipals.isEmpty() ? "Trust policy scoped to internal/service principals." : "Cross-account trust with conditions."));
        } catch (Exception ex) {
            perm.setEffectivePermissionsComplete(false);
            perm.setAnalysisNotes("Unable to parse trust policy JSON: " + ex.getMessage());
        }
        return perm;
    }

    private List<String> extractStrings(JsonNode node) {
        if (node == null || node.isNull()) return List.of();
        if (node.isTextual()) return List.of(node.asText());
        if (node.isArray()) {
            List<String> out = new ArrayList<>();
            node.forEach(item -> {
                if (item.isTextual()) out.add(item.asText());
            });
            return out;
        }
        return List.of();
    }

    private String extractAccountFromArn(String arn) {
        if (arn == null) return null;
        Matcher m = AWS_ACCOUNT_ARN_PATTERN.matcher(arn);
        return m.matches() ? m.group(1) : null;
    }
}

