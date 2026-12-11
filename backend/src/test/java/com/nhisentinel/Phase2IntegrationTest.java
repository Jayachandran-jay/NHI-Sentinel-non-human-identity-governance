package com.nhisentinel;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nhisentinel.connector.CloudIdentityDiscoveryConnector;
import com.nhisentinel.connector.CloudProvider;
import com.nhisentinel.connector.DiscoveredIdentityRecord;
import com.nhisentinel.connector.DiscoveryBatchResult;
import com.nhisentinel.connector.aws.AwsStsClientFactory;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import software.amazon.awssdk.services.sts.StsClient;
import software.amazon.awssdk.services.sts.model.AssumeRoleRequest;
import software.amazon.awssdk.services.sts.model.AssumeRoleResponse;
import software.amazon.awssdk.services.sts.model.Credentials;
import software.amazon.awssdk.services.sts.model.GetCallerIdentityResponse;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class Phase2IntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private AwsStsClientFactory stsClientFactory;

    @MockitoBean
    private CloudIdentityDiscoveryConnector discoveryConnector;

    @Test
    void discoveryScanNormalizesIdentitiesIdempotentlyPreservesPartialAndSupportsInventoryFilters() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String emailA = "p2-a-" + suffix + "@acme.test";
        String emailB = "p2-b-" + suffix + "@globex.test";
        String accountNumber = "23" + String.format("%010d", Math.abs(suffix.hashCode()) % 1_000_000_000L);

        String tokenA = registerAndGetToken(emailA, "Acme P2 " + suffix);
        String tokenB = registerAndGetToken(emailB, "Globex P2 " + suffix);

        String createAccountRes = mockMvc.perform(post("/api/v1/accounts")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "provider": "AWS",
                                  "accountIdentifier": "%s",
                                  "displayName": "P2 Prod AWS",
                                  "environment": "PRODUCTION",
                                  "roleArn": "arn:aws:iam::%s:role/NHISentinelReadOnly",
                                  "externalId": "nhi-ext-p2-123456",
                                  "region": "us-east-1"
                                }
                                """.formatted(accountNumber, accountNumber)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String accountId = objectMapper.readTree(createAccountRes).get("id").asText();

        // Unvalidated account cannot be scanned
        mockMvc.perform(post("/api/v1/accounts/" + accountId + "/scans")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("ACCOUNT_NOT_VALIDATED"));

        // Mock STS validation
        StsClient mockBase = mock(StsClient.class);
        StsClient mockSession = mock(StsClient.class);
        when(stsClientFactory.createBaseClient("us-east-1")).thenReturn(mockBase);
        when(mockBase.assumeRole(any(AssumeRoleRequest.class))).thenReturn(
                AssumeRoleResponse.builder()
                        .credentials(Credentials.builder()
                                .accessKeyId("ASIA1")
                                .secretAccessKey("sec")
                                .sessionToken("tok")
                                .expiration(Instant.now().plusSeconds(900))
                                .build())
                        .build()
        );
        when(stsClientFactory.createSessionClient(eq("us-east-1"), any())).thenReturn(mockSession);
        when(mockSession.getCallerIdentity()).thenReturn(
                GetCallerIdentityResponse.builder()
                        .account(accountNumber)
                        .arn("arn:aws:sts::" + accountNumber + ":assumed-role/NHISentinelReadOnly/val")
                        .build()
        );

        mockMvc.perform(post("/api/v1/accounts/" + accountId + "/validate")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.connectionStatus").value("CONNECTED"));

        // Configure mocked discovery connector for full scan (2 identities)
        when(discoveryConnector.provider()).thenReturn(CloudProvider.AWS);
        DiscoveredIdentityRecord userRec = new DiscoveredIdentityRecord(
                CloudProvider.AWS,
                "arn:aws:iam::" + accountNumber + ":user/deploy-bot",
                "IAM_USER",
                "deploy-bot",
                "arn:aws:iam::" + accountNumber + ":user/deploy-bot",
                "/",
                Instant.now().minusSeconds(10000),
                null,
                List.of(Map.of("policyName", "ReadOnlyAccess", "policyArn", "arn:aws:iam::aws:policy/ReadOnlyAccess")),
                List.of(),
                List.of(Map.of("accessKeyId", "AKIA123", "status", "Active")),
                List.of(),
                Map.of("Team", "Platform"),
                Map.of("userId", "AIDA1")
        );
        DiscoveredIdentityRecord roleRec = new DiscoveredIdentityRecord(
                CloudProvider.AWS,
                "arn:aws:iam::" + accountNumber + ":role/app-worker-role",
                "IAM_ROLE",
                "app-worker-role",
                "arn:aws:iam::" + accountNumber + ":role/app-worker-role",
                "/",
                Instant.now().minusSeconds(5000),
                "{\"Version\":\"2012-10-17\"}",
                List.of(),
                List.of(Map.of("policyName", "S3Access")),
                List.of(),
                List.of("arn:aws:iam::" + accountNumber + ":instance-profile/app-worker"),
                Map.of(),
                Map.of("roleId", "AROA1")
        );

        when(discoveryConnector.discover(any()))
                .thenReturn(new DiscoveryBatchResult(List.of(userRec, roleRec), false, List.of()));

        // Run Scan 1 (full)
        mockMvc.perform(post("/api/v1/accounts/" + accountId + "/scans")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.discoveredCount").value(2))
                .andExpect(jsonPath("$.partialScan").value(false));

        // Run Scan 2 (partial scan returning only userRec) -> roleRec MUST remain presentInLastScan=true
        when(discoveryConnector.discover(any()))
                .thenReturn(new DiscoveryBatchResult(List.of(userRec), true, List.of("Role listing throttled")));

        mockMvc.perform(post("/api/v1/accounts/" + accountId + "/scans")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.status").value("COMPLETED_PARTIAL"))
                .andExpect(jsonPath("$.partialScan").value(true));

        // Verify inventory has 2 identities (idempotent, not 3) and both have presentInLastScan=true
        String invRes = mockMvc.perform(get("/api/v1/identities")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.items[*].presentInLastScan", everyItem(is(true))))
                .andReturn().getResponse().getContentAsString();

        JsonNode invJson = objectMapper.readTree(invRes);
        String firstId = invJson.get("items").get(0).get("id").asText();

        // Filter by identityType=IAM_USER
        mockMvc.perform(get("/api/v1/identities?identityType=IAM_USER&search=deploy")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.items[0].displayName").value("deploy-bot"));

        // History endpoint returns observations
        mockMvc.perform(get("/api/v1/identities/" + firstId + "/history")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements", greaterThanOrEqualTo(1)));

        // Tenant isolation: Org B sees 0 identities and gets 404 on Org A's identity
        mockMvc.perform(get("/api/v1/identities")
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));

        mockMvc.perform(get("/api/v1/identities/" + firstId)
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());
    }

    private String registerAndGetToken(String email, String orgName) throws Exception {
        String res = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Test Admin",
                                  "email": "%s",
                                  "password": "StrongPassword123!",
                                  "organizationName": "%s"
                                }
                                """.formatted(email, orgName)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(res).get("accessToken").asText();
    }
}

