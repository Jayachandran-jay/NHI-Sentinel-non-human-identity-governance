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
import java.time.temporal.ChronoUnit;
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
class Phase4IntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private AwsStsClientFactory stsClientFactory;

    @MockitoBean
    private CloudIdentityDiscoveryConnector discoveryConnector;

    @Test
    void riskEngineEscalatesCriticalRisksPreventsDuplicatesAndResolvesOnOwnerAssignment() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String email = "p4-" + suffix + "@acme.test";
        String accountNumber = "45" + String.format("%010d", Math.abs(suffix.hashCode()) % 1_000_000_000L);

        String regRes = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Phase4 Admin",
                                  "email": "%s",
                                  "password": "StrongPassword123!",
                                  "organizationName": "Acme P4 %s"
                                }
                                """.formatted(email, suffix)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String token = objectMapper.readTree(regRes).get("accessToken").asText();

        String accRes = mockMvc.perform(post("/api/v1/accounts")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "provider": "AWS",
                                  "accountIdentifier": "%s",
                                  "displayName": "P4 Prod AWS",
                                  "environment": "PRODUCTION",
                                  "roleArn": "arn:aws:iam::%s:role/NHISentinelReadOnly",
                                  "externalId": "nhi-ext-p4-123456",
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

        Instant oldKey = Instant.now().minus(200, ChronoUnit.DAYS);
        DiscoveredIdentityRecord criticalUser = new DiscoveredIdentityRecord(
                CloudProvider.AWS,
                "arn:aws:iam::" + accountNumber + ":user/unowned-prod-admin",
                "IAM_USER",
                "unowned-prod-admin",
                "arn:aws:iam::" + accountNumber + ":user/unowned-prod-admin",
                "/",
                oldKey,
                null,
                List.of(Map.of("policyName", "AdministratorAccess", "policyArn", "arn:aws:iam::aws:policy/AdministratorAccess")),
                List.of(),
                List.of(Map.of("accessKeyId", "AKIA999", "status", "Active", "createDate", oldKey.toString())),
                List.of(),
                Map.of(),
                Map.of("userId", "AIDA4")
        );

        when(discoveryConnector.provider()).thenReturn(CloudProvider.AWS);
        when(discoveryConnector.discover(any()))
                .thenReturn(new DiscoveryBatchResult(List.of(criticalUser), false, List.of()));

        mockMvc.perform(post("/api/v1/accounts/" + accountId + "/scans")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isAccepted());

        String invRes = mockMvc.perform(get("/api/v1/identities")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String identityId = objectMapper.readTree(invRes).get("items").get(0).get("id").asText();

        // Check escalated risk assessment
        mockMvc.perform(get("/api/v1/identities/" + identityId + "/risk")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.severity").value("CRITICAL"))
                .andExpect(jsonPath("$.escalationApplied").value(true))
                .andExpect(jsonPath("$.overallScore", greaterThanOrEqualTo(85.0)))
                .andExpect(jsonPath("$.explanation.formula").isNotEmpty());

        // Count initial findings
        String findingsRes1 = mockMvc.perform(get("/api/v1/findings")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[*].findingKey", hasItems("UNOWNED_PRODUCTION_IDENTITY", "ADMIN_PRIVILEGE", "STALE_ACCESS_KEY")))
                .andReturn().getResponse().getContentAsString();
        int initialCount = objectMapper.readTree(findingsRes1).get("totalElements").asInt();

        // Re-run risk assessment -> duplicate finding prevention must keep totalElements identical
        mockMvc.perform(post("/api/v1/risk/assessments")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"identityId\":\"" + identityId + "\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/findings")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(initialCount));

        // Assign verified owner -> ownershipScore becomes 0 and UNOWNED_PRODUCTION_IDENTITY becomes RESOLVED
        mockMvc.perform(patch("/api/v1/identities/" + identityId + "/owner")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "ownerName": "Core Security",
                                  "ownerEmail": "sec@acme.test"
                                }
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/v1/identities/" + identityId + "/risk")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ownershipScore").value(0.0));

        mockMvc.perform(get("/api/v1/findings?status=RESOLVED")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[*].findingKey", hasItem("UNOWNED_PRODUCTION_IDENTITY")));

        // Verify dashboard reflects highRiskIdentities and criticalFindings
        mockMvc.perform(get("/api/v1/dashboard/summary")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.highRiskIdentities").value(1))
                .andExpect(jsonPath("$.criticalFindings", greaterThanOrEqualTo(1)));
    }
}

