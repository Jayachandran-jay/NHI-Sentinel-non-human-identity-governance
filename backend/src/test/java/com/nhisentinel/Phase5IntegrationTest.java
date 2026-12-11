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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class Phase5IntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private AwsStsClientFactory stsClientFactory;

    @MockitoBean
    private CloudIdentityDiscoveryConnector discoveryConnector;

    @Test
    void lifecycleEnginePolicyVersioningAndPeriodicReviewWorkflow() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String email = "p5-" + suffix + "@acme.test";
        String accountNumber = "56" + String.format("%010d", Math.abs(suffix.hashCode()) % 1_000_000_000L);

        String regRes = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Phase5 Admin",
                                  "email": "%s",
                                  "password": "StrongPassword123!",
                                  "organizationName": "Acme P5 %s"
                                }
                                """.formatted(email, suffix)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String token = objectMapper.readTree(regRes).get("accessToken").asText();

        // 1. Default policies seeded automatically
        String polRes = mockMvc.perform(get("/api/v1/policies")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(4)))
                .andExpect(jsonPath("$[*].policyKey", hasItems("POL_PROD_OWNER_REQUIRED", "POL_NO_ADMIN_WILDCARD", "POL_CREDENTIAL_ROTATION_90D", "POL_PERIODIC_REVIEW_90D")))
                .andReturn().getResponse().getContentAsString();
        String firstPolicyId = objectMapper.readTree(polRes).get(0).get("id").asText();

        // 2. Update policy creates version 2
        mockMvc.perform(patch("/api/v1/policies/" + firstPolicyId)
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "enabled": false,
                                  "severity": "MEDIUM",
                                  "approvalRequired": true,
                                  "autoEnforce": false
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.currentVersion").value(2))
                .andExpect(jsonPath("$.enabled").value(false));

        // 3. Onboard, validate, and scan identity -> automated trigger sets REVIEW_REQUIRED
        String accRes = mockMvc.perform(post("/api/v1/accounts")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "provider": "AWS",
                                  "accountIdentifier": "%s",
                                  "displayName": "P5 Prod AWS",
                                  "environment": "PRODUCTION",
                                  "roleArn": "arn:aws:iam::%s:role/NHISentinelReadOnly",
                                  "externalId": "nhi-ext-p5-123456",
                                  "region": "us-east-1"
                                }
                                """.formatted(accountNumber, accountNumber)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String accountId = objectMapper.readTree(accRes).get("id").asText();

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
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        when(discoveryConnector.provider()).thenReturn(CloudProvider.AWS);
        when(discoveryConnector.discover(any())).thenReturn(new DiscoveryBatchResult(
                List.of(new DiscoveredIdentityRecord(
                        CloudProvider.AWS,
                        "arn:aws:iam::" + accountNumber + ":role/review-role",
                        "IAM_ROLE",
                        "review-role",
                        "arn:aws:iam::" + accountNumber + ":role/review-role",
                        "/",
                        Instant.now().minusSeconds(1000),
                        null,
                        List.of(),
                        List.of(),
                        List.of(),
                        List.of(),
                        Map.of(),
                        Map.of()
                )),
                false,
                List.of()
        ));

        mockMvc.perform(post("/api/v1/accounts/" + accountId + "/scans")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isAccepted());

        String invRes = mockMvc.perform(get("/api/v1/identities")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].lifecycleState").value("REVIEW_REQUIRED"))
                .andReturn().getResponse().getContentAsString();
        String identityId = objectMapper.readTree(invRes).get("items").get(0).get("id").asText();

        // 4. Complete periodic review -> transitions to ACTIVE
        mockMvc.perform(post("/api/v1/identities/" + identityId + "/review")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "decision": "APPROVE_ACTIVE",
                                  "notes": "Verified by architecture review board"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.toState").value("ACTIVE"));

        mockMvc.perform(get("/api/v1/lifecycle/events")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements", greaterThanOrEqualTo(2)));
    }
}

