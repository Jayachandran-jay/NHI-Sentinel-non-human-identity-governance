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
class Phase3IntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private AwsStsClientFactory stsClientFactory;

    @MockitoBean
    private CloudIdentityDiscoveryConnector discoveryConnector;

    @Test
    void phase3AnalyzesOwnershipPermissionsCredentialsActivityAndVerifiesOwnerAssignment() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String email = "p3-" + suffix + "@acme.test";
        String accountNumber = "34" + String.format("%010d", Math.abs(suffix.hashCode()) % 1_000_000_000L);

        String regRes = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Phase3 Admin",
                                  "email": "%s",
                                  "password": "StrongPassword123!",
                                  "organizationName": "Acme P3 %s"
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
                                  "displayName": "P3 AWS",
                                  "environment": "PRODUCTION",
                                  "roleArn": "arn:aws:iam::%s:role/NHISentinelReadOnly",
                                  "externalId": "nhi-ext-p3-123456",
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

        Instant oldKeyDate = Instant.now().minus(125, ChronoUnit.DAYS);
        Instant oldRoleUsedDate = Instant.now().minus(105, ChronoUnit.DAYS);

        DiscoveredIdentityRecord adminUser = new DiscoveredIdentityRecord(
                CloudProvider.AWS,
                "arn:aws:iam::" + accountNumber + ":user/legacy-admin-bot",
                "IAM_USER",
                "legacy-admin-bot",
                "arn:aws:iam::" + accountNumber + ":user/legacy-admin-bot",
                "/",
                oldKeyDate,
                null,
                List.of(Map.of("policyName", "AdministratorAccess", "policyArn", "arn:aws:iam::aws:policy/AdministratorAccess")),
                List.of(),
                List.of(Map.of("accessKeyId", "AKIAOLD123", "status", "Active", "createDate", oldKeyDate.toString())),
                List.of(),
                Map.of("Team", "Payments"),
                Map.of("userId", "AIDA1")
        );

        DiscoveredIdentityRecord broadRole = new DiscoveredIdentityRecord(
                CloudProvider.AWS,
                "arn:aws:iam::" + accountNumber + ":role/open-trust-role",
                "IAM_ROLE",
                "open-trust-role",
                "arn:aws:iam::" + accountNumber + ":role/open-trust-role",
                "/",
                oldKeyDate,
                "{\"Version\":\"2012-10-17\",\"Statement\":[{\"Effect\":\"Allow\",\"Principal\":\"*\",\"Action\":\"sts:AssumeRole\"}]}",
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                Map.of(),
                Map.of("roleId", "AROA1", "roleLastUsedDate", oldRoleUsedDate.toString(), "roleLastUsedRegion", "us-east-1")
        );

        when(discoveryConnector.provider()).thenReturn(CloudProvider.AWS);
        when(discoveryConnector.discover(any()))
                .thenReturn(new DiscoveryBatchResult(List.of(adminUser, broadRole), false, List.of()));

        mockMvc.perform(post("/api/v1/accounts/" + accountId + "/scans")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isAccepted());

        String invRes = mockMvc.perform(get("/api/v1/identities?sortBy=displayName&sortDir=asc")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andReturn().getResponse().getContentAsString();

        JsonNode items = objectMapper.readTree(invRes).get("items");
        String userId = items.get(0).get("id").asText(); // legacy-admin-bot
        String roleId = items.get(1).get("id").asText(); // open-trust-role

        // Verify Permission Analysis on user (AdministratorAccess) and role (broad trust)
        mockMvc.perform(get("/api/v1/identities/" + userId + "/permissions")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].isAdministrative").value(true))
                .andExpect(jsonPath("$[0].hasWildcardAction").value(true));

        mockMvc.perform(get("/api/v1/identities/" + roleId + "/permissions")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].broadTrustPolicy").value(true));

        // Verify Credential Analysis on user (non-compliant 125-day-old key)
        mockMvc.perform(get("/api/v1/identities/" + userId + "/credentials")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].rotationCompliant").value(false))
                .andExpect(jsonPath("$[0].ageDays", greaterThanOrEqualTo(120)))
                .andExpect(jsonPath("$[0].anomalies", hasItems("KEY_AGE_EXCEEDS_90_DAYS", "ACTIVE_KEY_NEVER_USED")));

        // Verify Activity Analysis: user has missing telemetry -> INSUFFICIENT_EVIDENCE (not inactive)
        mockMvc.perform(get("/api/v1/identities/" + userId + "/activity")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].telemetryStatus").value("INSUFFICIENT_EVIDENCE"))
                .andExpect(jsonPath("$[0].inactivityCandidate").value(false));

        // Role has 105-day-old telemetry -> INACTIVE_CANDIDATE
        mockMvc.perform(get("/api/v1/identities/" + roleId + "/activity")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].telemetryStatus").value("INACTIVE_CANDIDATE"))
                .andExpect(jsonPath("$[0].inactivityCandidate").value(true));

        // Assign verified owner to user
        mockMvc.perform(patch("/api/v1/identities/" + userId + "/owner")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "ownerName": "Payments Platform Team",
                                  "ownerEmail": "payments@acme.test",
                                  "workloadAssociation": "checkout-worker"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ownershipType").value("VERIFIED"))
                .andExpect(jsonPath("$.ownerName").value("Payments Platform Team"));

        // Verify dashboard reflects 1 unowned (role) and 1 credential requiring review
        mockMvc.perform(get("/api/v1/dashboard/summary")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.unownedIdentities").value(1))
                .andExpect(jsonPath("$.credentialsRequiringReview").value(1));

        // Verify org-wide Phase 3 endpoints
        mockMvc.perform(get("/api/v1/permissions").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2));
        mockMvc.perform(get("/api/v1/credentials").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1));
        mockMvc.perform(get("/api/v1/activity").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2));
    }
}

