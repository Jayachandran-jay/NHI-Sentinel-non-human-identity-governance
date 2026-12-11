package com.nhisentinel.connector.aws;

import com.nhisentinel.connector.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.auth.credentials.AwsSessionCredentials;
import software.amazon.awssdk.services.iam.IamClient;
import software.amazon.awssdk.services.iam.model.*;
import software.amazon.awssdk.services.sts.StsClient;
import software.amazon.awssdk.services.sts.model.AssumeRoleRequest;
import software.amazon.awssdk.services.sts.model.AssumeRoleResponse;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.*;

@Component
@Profile("!demo")
public class AwsIamDiscoveryConnector implements CloudIdentityDiscoveryConnector {

    private static final Logger log = LoggerFactory.getLogger(AwsIamDiscoveryConnector.class);

    private final AwsStsClientFactory stsClientFactory;
    private final AwsIamClientFactory iamClientFactory;
    private final RetryExecutor retryExecutor;

    @Autowired
    public AwsIamDiscoveryConnector(AwsStsClientFactory stsClientFactory, AwsIamClientFactory iamClientFactory) {
        this(stsClientFactory, iamClientFactory, new RetryExecutor(4, 150));
    }

    public AwsIamDiscoveryConnector(AwsStsClientFactory stsClientFactory,
                                    AwsIamClientFactory iamClientFactory,
                                    RetryExecutor retryExecutor) {
        this.stsClientFactory = stsClientFactory;
        this.iamClientFactory = iamClientFactory;
        this.retryExecutor = retryExecutor;
    }

    @Override
    public CloudProvider provider() {
        return CloudProvider.AWS;
    }

    @Override
    public DiscoveryBatchResult discover(ConnectionValidationRequest config) {
        String region = (config.region() == null || config.region().isBlank()) ? "us-east-1" : config.region().trim();
        AwsSessionCredentials sessionCredentials = assumeDiscoveryRole(config, region);

        List<DiscoveredIdentityRecord> records = new ArrayList<>();
        List<String> warnings = new ArrayList<>();
        boolean partial = false;

        try (IamClient iam = iamClientFactory.createClient(sessionCredentials)) {
            partial |= discoverUsers(iam, records, warnings);
            partial |= discoverRoles(iam, records, warnings);
        }

        return new DiscoveryBatchResult(records, partial, warnings);
    }

    private AwsSessionCredentials assumeDiscoveryRole(ConnectionValidationRequest config, String region) {
        try (StsClient sts = stsClientFactory.createBaseClient(region)) {
            AssumeRoleResponse response = retryExecutor.execute(() -> sts.assumeRole(
                    AssumeRoleRequest.builder()
                            .roleArn(config.roleArn())
                            .externalId(config.externalId())
                            .roleSessionName("nhi-sentinel-discovery")
                            .durationSeconds(1800)
                            .build()
            ));
            var creds = response.credentials();
            return AwsSessionCredentials.create(creds.accessKeyId(), creds.secretAccessKey(), creds.sessionToken());
        }
    }

    private boolean discoverUsers(IamClient iam, List<DiscoveredIdentityRecord> records, List<String> warnings) {
        boolean partial = false;
        String marker = null;
        do {
            final String currentMarker = marker;
            ListUsersResponse response = retryExecutor.execute(() -> iam.listUsers(
                    ListUsersRequest.builder().marker(currentMarker).maxItems(100).build()
            ));
            for (User user : response.users()) {
                try {
                    records.add(buildUserRecord(iam, user));
                } catch (Exception ex) {
                    partial = true;
                    warnings.add("Partial enrichment failure for IAM user " + user.userName() + ": " + ex.getMessage());
                    log.warn("Partial failure enriching IAM user {}: {}", user.userName(), ex.getMessage());
                }
            }
            marker = Boolean.TRUE.equals(response.isTruncated()) ? response.marker() : null;
        } while (marker != null);
        return partial;
    }

    private DiscoveredIdentityRecord buildUserRecord(IamClient iam, User user) {
        List<Map<String, String>> attachedPolicies = listAllAttachedUserPolicies(iam, user.userName());
        List<Map<String, String>> inlinePolicies = listAllInlineUserPolicies(iam, user.userName());
        List<Map<String, Object>> accessKeys = listAllAccessKeys(iam, user.userName());
        Map<String, String> tags = toTagMap(user.tags());

        Map<String, Object> extra = new LinkedHashMap<>();
        extra.put("userId", user.userId());
        if (user.passwordLastUsed() != null) {
            extra.put("passwordLastUsed", user.passwordLastUsed().toString());
        }

        return new DiscoveredIdentityRecord(
                CloudProvider.AWS,
                user.arn(),
                "IAM_USER",
                user.userName(),
                user.arn(),
                user.path(),
                user.createDate(),
                null,
                attachedPolicies,
                inlinePolicies,
                accessKeys,
                List.of(),
                tags,
                extra
        );
    }

    private boolean discoverRoles(IamClient iam, List<DiscoveredIdentityRecord> records, List<String> warnings) {
        boolean partial = false;
        String marker = null;
        do {
            final String currentMarker = marker;
            ListRolesResponse response = retryExecutor.execute(() -> iam.listRoles(
                    ListRolesRequest.builder().marker(currentMarker).maxItems(100).build()
            ));
            for (Role role : response.roles()) {
                try {
                    records.add(buildRoleRecord(iam, role));
                } catch (Exception ex) {
                    partial = true;
                    warnings.add("Partial enrichment failure for IAM role " + role.roleName() + ": " + ex.getMessage());
                    log.warn("Partial failure enriching IAM role {}: {}", role.roleName(), ex.getMessage());
                }
            }
            marker = Boolean.TRUE.equals(response.isTruncated()) ? response.marker() : null;
        } while (marker != null);
        return partial;
    }

    private DiscoveredIdentityRecord buildRoleRecord(IamClient iam, Role role) {
        List<Map<String, String>> attachedPolicies = listAllAttachedRolePolicies(iam, role.roleName());
        List<Map<String, String>> inlinePolicies = listAllInlineRolePolicies(iam, role.roleName());
        List<String> instanceProfiles = listAllInstanceProfilesForRole(iam, role.roleName());
        Map<String, String> tags = toTagMap(role.tags());

        String decodedTrustPolicy = null;
        if (role.assumeRolePolicyDocument() != null) {
            decodedTrustPolicy = URLDecoder.decode(role.assumeRolePolicyDocument(), StandardCharsets.UTF_8);
        }

        boolean isServiceLinked = role.path() != null && role.path().startsWith("/aws-service-role/");
        String rawType = isServiceLinked ? "SERVICE_LINKED_ROLE" : "IAM_ROLE";

        Map<String, Object> extra = new LinkedHashMap<>();
        extra.put("roleId", role.roleId());
        if (role.maxSessionDuration() != null) {
            extra.put("maxSessionDuration", role.maxSessionDuration());
        }
        if (role.roleLastUsed() != null && role.roleLastUsed().lastUsedDate() != null) {
            extra.put("roleLastUsedDate", role.roleLastUsed().lastUsedDate().toString());
            if (role.roleLastUsed().region() != null) {
                extra.put("roleLastUsedRegion", role.roleLastUsed().region());
            }
        }

        return new DiscoveredIdentityRecord(
                CloudProvider.AWS,
                role.arn(),
                rawType,
                role.roleName(),
                role.arn(),
                role.path(),
                role.createDate(),
                decodedTrustPolicy,
                attachedPolicies,
                inlinePolicies,
                List.of(),
                instanceProfiles,
                tags,
                extra
        );
    }

    private List<Map<String, String>> listAllAttachedUserPolicies(IamClient iam, String userName) {
        List<Map<String, String>> list = new ArrayList<>();
        String marker = null;
        do {
            final String m = marker;
            var res = retryExecutor.execute(() -> iam.listAttachedUserPolicies(
                    ListAttachedUserPoliciesRequest.builder().userName(userName).marker(m).build()
            ));
            for (AttachedPolicy p : res.attachedPolicies()) {
                list.add(Map.of("policyName", p.policyName(), "policyArn", p.policyArn()));
            }
            marker = Boolean.TRUE.equals(res.isTruncated()) ? res.marker() : null;
        } while (marker != null);
        return list;
    }

    private List<Map<String, String>> listAllInlineUserPolicies(IamClient iam, String userName) {
        List<Map<String, String>> list = new ArrayList<>();
        String marker = null;
        do {
            final String m = marker;
            var res = retryExecutor.execute(() -> iam.listUserPolicies(
                    ListUserPoliciesRequest.builder().userName(userName).marker(m).build()
            ));
            for (String policyName : res.policyNames()) {
                list.add(Map.of("policyName", policyName));
            }
            marker = Boolean.TRUE.equals(res.isTruncated()) ? res.marker() : null;
        } while (marker != null);
        return list;
    }

    private List<Map<String, Object>> listAllAccessKeys(IamClient iam, String userName) {
        List<Map<String, Object>> list = new ArrayList<>();
        String marker = null;
        do {
            final String m = marker;
            var res = retryExecutor.execute(() -> iam.listAccessKeys(
                    ListAccessKeysRequest.builder().userName(userName).marker(m).build()
            ));
            for (AccessKeyMetadata key : res.accessKeyMetadata()) {
                Map<String, Object> keyMap = new LinkedHashMap<>();
                keyMap.put("accessKeyId", key.accessKeyId());
                keyMap.put("status", key.statusAsString());
                if (key.createDate() != null) {
                    keyMap.put("createDate", key.createDate().toString());
                }
                try {
                    var lastUsed = retryExecutor.execute(() -> iam.getAccessKeyLastUsed(
                            GetAccessKeyLastUsedRequest.builder().accessKeyId(key.accessKeyId()).build()
                    ));
                    if (lastUsed.accessKeyLastUsed() != null && lastUsed.accessKeyLastUsed().lastUsedDate() != null) {
                        keyMap.put("lastUsedDate", lastUsed.accessKeyLastUsed().lastUsedDate().toString());
                        keyMap.put("lastUsedService", lastUsed.accessKeyLastUsed().serviceName());
                        keyMap.put("lastUsedRegion", lastUsed.accessKeyLastUsed().region());
                    }
                } catch (Exception ignored) {
                    // Graceful degradation if GetAccessKeyLastUsed is unavailable
                }
                list.add(keyMap);
            }
            marker = Boolean.TRUE.equals(res.isTruncated()) ? res.marker() : null;
        } while (marker != null);
        return list;
    }

    private List<Map<String, String>> listAllAttachedRolePolicies(IamClient iam, String roleName) {
        List<Map<String, String>> list = new ArrayList<>();
        String marker = null;
        do {
            final String m = marker;
            var res = retryExecutor.execute(() -> iam.listAttachedRolePolicies(
                    ListAttachedRolePoliciesRequest.builder().roleName(roleName).marker(m).build()
            ));
            for (AttachedPolicy p : res.attachedPolicies()) {
                list.add(Map.of("policyName", p.policyName(), "policyArn", p.policyArn()));
            }
            marker = Boolean.TRUE.equals(res.isTruncated()) ? res.marker() : null;
        } while (marker != null);
        return list;
    }

    private List<Map<String, String>> listAllInlineRolePolicies(IamClient iam, String roleName) {
        List<Map<String, String>> list = new ArrayList<>();
        String marker = null;
        do {
            final String m = marker;
            var res = retryExecutor.execute(() -> iam.listRolePolicies(
                    ListRolePoliciesRequest.builder().roleName(roleName).marker(m).build()
            ));
            for (String policyName : res.policyNames()) {
                list.add(Map.of("policyName", policyName));
            }
            marker = Boolean.TRUE.equals(res.isTruncated()) ? res.marker() : null;
        } while (marker != null);
        return list;
    }

    private List<String> listAllInstanceProfilesForRole(IamClient iam, String roleName) {
        List<String> profiles = new ArrayList<>();
        String marker = null;
        do {
            final String m = marker;
            var res = retryExecutor.execute(() -> iam.listInstanceProfilesForRole(
                    ListInstanceProfilesForRoleRequest.builder().roleName(roleName).marker(m).build()
            ));
            for (InstanceProfile ip : res.instanceProfiles()) {
                profiles.add(ip.arn());
            }
            marker = Boolean.TRUE.equals(res.isTruncated()) ? res.marker() : null;
        } while (marker != null);
        return profiles;
    }

    private Map<String, String> toTagMap(List<Tag> tags) {
        if (tags == null || tags.isEmpty()) return Map.of();
        Map<String, String> map = new LinkedHashMap<>();
        for (Tag tag : tags) {
            if (tag.key() != null) {
                map.put(tag.key(), tag.value() != null ? tag.value() : "");
            }
        }
        return map;
    }
}
