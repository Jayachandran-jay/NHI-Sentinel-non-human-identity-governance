package com.nhisentinel.connector.aws;

import com.nhisentinel.connector.ConnectionValidationRequest;
import com.nhisentinel.connector.DiscoveryBatchResult;
import com.nhisentinel.connector.RetryExecutor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import software.amazon.awssdk.awscore.exception.AwsErrorDetails;
import software.amazon.awssdk.services.iam.IamClient;
import software.amazon.awssdk.services.iam.model.*;
import software.amazon.awssdk.services.sts.StsClient;
import software.amazon.awssdk.services.sts.model.AssumeRoleRequest;
import software.amazon.awssdk.services.sts.model.AssumeRoleResponse;
import software.amazon.awssdk.services.sts.model.Credentials;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AwsIamDiscoveryConnectorTest {

    @Mock
    private AwsStsClientFactory stsClientFactory;
    @Mock
    private AwsIamClientFactory iamClientFactory;
    @Mock
    private StsClient stsClient;
    @Mock
    private IamClient iamClient;

    private AwsIamDiscoveryConnector connector;

    @BeforeEach
    void setUp() {
        when(stsClientFactory.createBaseClient("us-east-1")).thenReturn(stsClient);
        when(stsClient.assumeRole(any(AssumeRoleRequest.class))).thenReturn(
                AssumeRoleResponse.builder()
                        .credentials(Credentials.builder()
                                .accessKeyId("ASIA123")
                                .secretAccessKey("sec")
                                .sessionToken("tok")
                                .expiration(Instant.now().plusSeconds(1800))
                                .build())
                        .build()
        );
        when(iamClientFactory.createClient(any())).thenReturn(iamClient);
        connector = new AwsIamDiscoveryConnector(stsClientFactory, iamClientFactory, new RetryExecutor(3, 1));
    }

    @Test
    void discoversPaginatedUsersRolesAndServiceLinkedRolesWithThrottlingRetry() {
        User user1 = User.builder()
                .userId("AIDA1")
                .userName("ci-deploy-user")
                .arn("arn:aws:iam::123456789012:user/ci-deploy-user")
                .path("/")
                .createDate(Instant.now().minusSeconds(86400))
                .build();
        User user2 = User.builder()
                .userId("AIDA2")
                .userName("etl-bot")
                .arn("arn:aws:iam::123456789012:user/etl-bot")
                .path("/")
                .createDate(Instant.now().minusSeconds(3600))
                .build();

        // Simulate throttling on first listUsers call, then paginated pages
        when(iamClient.listUsers(any(ListUsersRequest.class)))
                .thenThrow(IamException.builder()
                        .statusCode(429)
                        .awsErrorDetails(AwsErrorDetails.builder().errorCode("Throttling").build())
                        .build())
                .thenReturn(ListUsersResponse.builder().users(user1).isTruncated(true).marker("m1").build())
                .thenReturn(ListUsersResponse.builder().users(user2).isTruncated(false).build());

        when(iamClient.listAccessKeys(any(ListAccessKeysRequest.class)))
                .thenReturn(ListAccessKeysResponse.builder()
                        .accessKeyMetadata(AccessKeyMetadata.builder()
                                .accessKeyId("AKIAEXAMPLE123")
                                .status(StatusType.ACTIVE)
                                .createDate(Instant.now().minusSeconds(864000))
                                .build())
                        .isTruncated(false)
                        .build());
        when(iamClient.getAccessKeyLastUsed(any(GetAccessKeyLastUsedRequest.class)))
                .thenReturn(GetAccessKeyLastUsedResponse.builder()
                        .accessKeyLastUsed(AccessKeyLastUsed.builder()
                                .lastUsedDate(Instant.now().minusSeconds(600))
                                .serviceName("s3")
                                .region("us-east-1")
                                .build())
                        .build());
        when(iamClient.listAttachedUserPolicies(any(ListAttachedUserPoliciesRequest.class)))
                .thenReturn(ListAttachedUserPoliciesResponse.builder().isTruncated(false).build());
        when(iamClient.listUserPolicies(any(ListUserPoliciesRequest.class)))
                .thenReturn(ListUserPoliciesResponse.builder().isTruncated(false).build());

        Role appRole = Role.builder()
                .roleId("AROA1")
                .roleName("payments-api-role")
                .arn("arn:aws:iam::123456789012:role/payments-api-role")
                .path("/")
                .assumeRolePolicyDocument("%7B%22Version%22%3A%222012-10-17%22%7D")
                .createDate(Instant.now().minusSeconds(5000))
                .build();
        Role slr = Role.builder()
                .roleId("AROA2")
                .roleName("AWSServiceRoleForECS")
                .arn("arn:aws:iam::123456789012:role/aws-service-role/ecs.amazonaws.com/AWSServiceRoleForECS")
                .path("/aws-service-role/ecs.amazonaws.com/")
                .createDate(Instant.now().minusSeconds(5000))
                .build();

        when(iamClient.listRoles(any(ListRolesRequest.class)))
                .thenReturn(ListRolesResponse.builder().roles(appRole, slr).isTruncated(false).build());
        when(iamClient.listAttachedRolePolicies(any(ListAttachedRolePoliciesRequest.class)))
                .thenReturn(ListAttachedRolePoliciesResponse.builder().isTruncated(false).build());
        when(iamClient.listRolePolicies(any(ListRolePoliciesRequest.class)))
                .thenReturn(ListRolePoliciesResponse.builder().isTruncated(false).build());
        when(iamClient.listInstanceProfilesForRole(any(ListInstanceProfilesForRoleRequest.class)))
                .thenReturn(ListInstanceProfilesForRoleResponse.builder().isTruncated(false).build());

        DiscoveryBatchResult result = connector.discover(new ConnectionValidationRequest(
                "123456789012",
                "arn:aws:iam::123456789012:role/NHISentinelReadOnly",
                "ext-12345678",
                "us-east-1"
        ));

        assertThat(result.partial()).isFalse();
        assertThat(result.identities()).hasSize(4);
        assertThat(result.identities())
                .extracting("rawType")
                .containsExactlyInAnyOrder("IAM_USER", "IAM_USER", "IAM_ROLE", "SERVICE_LINKED_ROLE");
        assertThat(result.identities().get(2).trustPolicyDocument()).isEqualTo("{\"Version\":\"2012-10-17\"}");
    }

    @Test
    void marksBatchAsPartialWhenEnrichmentFailsForOneIdentity() {
        User user1 = User.builder()
                .userId("AIDA1")
                .userName("broken-user")
                .arn("arn:aws:iam::123456789012:user/broken-user")
                .path("/")
                .createDate(Instant.now())
                .build();
        when(iamClient.listUsers(any(ListUsersRequest.class)))
                .thenReturn(ListUsersResponse.builder().users(user1).isTruncated(false).build());
        when(iamClient.listAttachedUserPolicies(any(ListAttachedUserPoliciesRequest.class)))
                .thenThrow(IamException.builder().statusCode(403).message("AccessDenied").build());
        when(iamClient.listRoles(any(ListRolesRequest.class)))
                .thenReturn(ListRolesResponse.builder().isTruncated(false).build());

        DiscoveryBatchResult result = connector.discover(new ConnectionValidationRequest(
                "123456789012",
                "arn:aws:iam::123456789012:role/NHISentinelReadOnly",
                "ext-12345678",
                "us-east-1"
        ));

        assertThat(result.partial()).isTrue();
        assertThat(result.warnings()).hasSize(1);
    }
}

