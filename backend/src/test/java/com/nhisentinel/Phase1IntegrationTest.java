package com.nhisentinel;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nhisentinel.connector.aws.AwsStsClientFactory;
import com.nhisentinel.organization.entity.OrganizationMembership;
import com.nhisentinel.organization.entity.Role;
import com.nhisentinel.organization.entity.User;
import com.nhisentinel.organization.repository.OrganizationMembershipRepository;
import com.nhisentinel.organization.repository.OrganizationRepository;
import com.nhisentinel.organization.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import software.amazon.awssdk.services.sts.StsClient;
import software.amazon.awssdk.services.sts.model.AssumeRoleRequest;
import software.amazon.awssdk.services.sts.model.AssumeRoleResponse;
import software.amazon.awssdk.services.sts.model.Credentials;
import software.amazon.awssdk.services.sts.model.GetCallerIdentityResponse;

import java.time.Instant;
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
class Phase1IntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private OrganizationRepository organizationRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private OrganizationMembershipRepository membershipRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockitoBean
    private AwsStsClientFactory stsClientFactory;

    @Test
    void endToEndPhase1AuthCloudAccountValidationTenantIsolationAndRbac() throws Exception {
        String uniqueSuffix = UUID.randomUUID().toString().substring(0, 8);
        String emailA = "admin-a-" + uniqueSuffix + "@acme.test";
        String emailB = "admin-b-" + uniqueSuffix + "@globex.test";
        String auditorEmail = "auditor-a-" + uniqueSuffix + "@acme.test";

        // 1. Register Organization A
        String registerResA = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Alice Admin",
                                  "email": "%s",
                                  "password": "StrongPassword123!",
                                  "organizationName": "Acme Corp %s"
                                }
                                """.formatted(emailA, uniqueSuffix)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.accessToken").isNotEmpty())
                .andExpect(jsonPath("$.user.role").value("ADMIN"))
                .andReturn().getResponse().getContentAsString();

        JsonNode jsonA = objectMapper.readTree(registerResA);
        String tokenA = jsonA.get("accessToken").asText();
        UUID orgAId = UUID.fromString(jsonA.get("user").get("organizationId").asText());

        // 2. Register Organization B
        String registerResB = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Bob Admin",
                                  "email": "%s",
                                  "password": "StrongPassword123!",
                                  "organizationName": "Globex %s"
                                }
                                """.formatted(emailB, uniqueSuffix)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String tokenB = objectMapper.readTree(registerResB).get("accessToken").asText();

        // 3. Onboard AWS Account in Organization A
        String accountNumber = "12" + String.format("%010d", Math.abs(uniqueSuffix.hashCode()) % 1_000_000_000L);
        String createAccountRes = mockMvc.perform(post("/api/v1/accounts")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "provider": "AWS",
                                  "accountIdentifier": "%s",
                                  "displayName": "Acme Prod AWS",
                                  "environment": "PRODUCTION",
                                  "roleArn": "arn:aws:iam::%s:role/NHISentinelReadOnly",
                                  "externalId": "nhi-ext-secret-12345",
                                  "region": "us-east-1"
                                }
                                """.formatted(accountNumber, accountNumber)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.connectionStatus").value("PENDING_VALIDATION"))
                .andExpect(jsonPath("$.maskedExternalId").value("nhi****345"))
                .andReturn().getResponse().getContentAsString();

        String accountId = objectMapper.readTree(createAccountRes).get("id").asText();

        // 4. Tenant Isolation: Organization B cannot access or validate Organization A's account
        mockMvc.perform(get("/api/v1/accounts/" + accountId)
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/v1/accounts/" + accountId + "/validate")
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound());

        // 5. Mock AWS STS for validation in Organization A
        StsClient mockBase = mock(StsClient.class);
        StsClient mockSession = mock(StsClient.class);
        when(stsClientFactory.createBaseClient("us-east-1")).thenReturn(mockBase);
        when(mockBase.assumeRole(any(AssumeRoleRequest.class))).thenReturn(
                AssumeRoleResponse.builder()
                        .credentials(Credentials.builder()
                                .accessKeyId("ASIAMOCKKEY")
                                .secretAccessKey("mocksecret")
                                .sessionToken("mocktoken")
                                .expiration(Instant.now().plusSeconds(900))
                                .build())
                        .build()
        );
        when(stsClientFactory.createSessionClient(eq("us-east-1"), any())).thenReturn(mockSession);
        when(mockSession.getCallerIdentity()).thenReturn(
                GetCallerIdentityResponse.builder()
                        .account(accountNumber)
                        .arn("arn:aws:sts::" + accountNumber + ":assumed-role/NHISentinelReadOnly/nhi-sentinel-validation")
                        .build()
        );

        mockMvc.perform(post("/api/v1/accounts/" + accountId + "/validate")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.valid").value(true))
                .andExpect(jsonPath("$.connectionStatus").value("CONNECTED"))
                .andExpect(jsonPath("$.verifiedAccountId").value(accountNumber));

        // 6. Verify Dashboard & Audit Trail reflect real DB state
        mockMvc.perform(get("/api/v1/dashboard/summary")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalCloudAccounts").value(1))
                .andExpect(jsonPath("$.connectedAccounts").value(1));

        mockMvc.perform(get("/api/v1/audit/events")
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[*].action", hasItems("ORGANIZATION_REGISTERED", "CLOUD_ACCOUNT_REGISTERED", "CLOUD_CONNECTION_VALIDATED")));

        // 7. RBAC: Create AUDITOR in Org A and verify write operations are forbidden (403)
        User auditor = new User();
        auditor.setEmail(auditorEmail);
        auditor.setFullName("Audrey Auditor");
        auditor.setPasswordHash(passwordEncoder.encode("StrongPassword123!"));
        auditor = userRepository.save(auditor);

        OrganizationMembership membership = new OrganizationMembership();
        membership.setOrganization(organizationRepository.findById(orgAId).orElseThrow());
        membership.setUser(auditor);
        membership.setRole(Role.AUDITOR);
        membershipRepository.save(membership);

        String loginAuditorRes = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "%s", "password": "StrongPassword123!"}
                                """.formatted(auditorEmail)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String auditorToken = objectMapper.readTree(loginAuditorRes).get("accessToken").asText();

        mockMvc.perform(post("/api/v1/accounts/" + accountId + "/validate")
                        .header("Authorization", "Bearer " + auditorToken))
                .andExpect(status().isForbidden());
    }
}

