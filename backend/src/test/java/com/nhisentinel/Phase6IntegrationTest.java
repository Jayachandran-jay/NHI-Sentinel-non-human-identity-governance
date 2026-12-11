package com.nhisentinel;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nhisentinel.connector.CloudIdentityDiscoveryConnector;
import com.nhisentinel.connector.CloudProvider;
import com.nhisentinel.connector.DiscoveredIdentityRecord;
import com.nhisentinel.connector.DiscoveryBatchResult;
import com.nhisentinel.connector.aws.AwsIamClientFactory;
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
import software.amazon.awssdk.services.iam.IamClient;
import software.amazon.awssdk.services.iam.model.*;
import software.amazon.awssdk.services.sts.StsClient;
import software.amazon.awssdk.services.sts.model.AssumeRoleRequest;
import software.amazon.awssdk.services.sts.model.AssumeRoleResponse;
import software.amazon.awssdk.services.sts.model.Credentials;
import software.amazon.awssdk.services.sts.model.GetCallerIdentityResponse;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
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
class Phase6IntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private OrganizationRepository organizationRepository;

    @Autowired
    private OrganizationMembershipRepository membershipRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockitoBean
    private AwsStsClientFactory stsClientFactory;

    @MockitoBean
    private AwsIamClientFactory iamClientFactory;

    @MockitoBean
    private CloudIdentityDiscoveryConnector discoveryConnector;

    @Test
    void remediationApprovalBindingAuthorizationIdempotencyAndStalePlanRejection() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        String adminEmail = "p6-admin-" + suffix + "@acme.test";
        String approverEmail = "p6-approver-" + suffix + "@acme.test";
        String analystEmail = "p6-analyst-" + suffix + "@acme.test";
        String accountNumber = "67" + String.format("%010d", Math.abs(suffix.hashCode()) % 1_000_000_000L);

        // 1. Register Admin & Org
        String regRes = mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "fullName": "Phase6 Admin",
                                  "email": "%s",
                                  "password": "StrongPassword123!",
                                  "organizationName": "Acme P6 %s"
                                }
                                """.formatted(adminEmail, suffix)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        JsonNode regJson = objectMapper.readTree(regRes);
        String adminToken = regJson.get("accessToken").asText();
        UUID orgId = UUID.fromString(regJson.get("user").get("organizationId").asText());

        // Create APPROVER and SECURITY_ANALYST in same org
        String approverToken = createUserAndLogin(orgId, approverEmail, Role.APPROVER);
        String analystToken = createUserAndLogin(orgId, analystEmail, Role.SECURITY_ANALYST);

        // 2. Onboard, validate, and scan IAM user with unused key
        String accRes = mockMvc.perform(post("/api/v1/accounts")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "provider": "AWS",
                                  "accountIdentifier": "%s",
                                  "displayName": "P6 Prod AWS",
                                  "environment": "PRODUCTION",
                                  "roleArn": "arn:aws:iam::%s:role/NHISentinelReadOnly",
                                  "externalId": "nhi-ext-p6-123456",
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
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        DiscoveredIdentityRecord userRec = new DiscoveredIdentityRecord(
                CloudProvider.AWS,
                "arn:aws:iam::" + accountNumber + ":user/stale-key-bot",
                "IAM_USER",
                "stale-key-bot",
                "arn:aws:iam::" + accountNumber + ":user/stale-key-bot",
                "/",
                Instant.now().minusSeconds(10000),
                null,
                List.of(),
                List.of(),
                List.of(Map.of("accessKeyId", "AKIAUNUSED99", "status", "Active")),
                List.of(),
                Map.of(),
                Map.of()
        );
        when(discoveryConnector.provider()).thenReturn(CloudProvider.AWS);
        when(discoveryConnector.discover(any())).thenReturn(new DiscoveryBatchResult(List.of(userRec), false, List.of()));

        mockMvc.perform(post("/api/v1/accounts/" + accountId + "/scans")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isAccepted());

        String invRes = mockMvc.perform(get("/api/v1/identities")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        String identityId = objectMapper.readTree(invRes).get("items").get(0).get("id").asText();

        // 3. Default operationalMode is OBSERVE when omitted
        mockMvc.perform(post("/api/v1/remediations")
                        .header("Authorization", "Bearer " + analystToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "identityId": "%s",
                                  "actionType": "REQUEST_CREDENTIAL_ROTATION",
                                  "title": "Observe mode rotation check",
                                  "rationale": "Initial observation"
                                }
                                """.formatted(identityId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.operationalMode").value("OBSERVE"))
                .andExpect(jsonPath("$.status").value("PROPOSED"));

        // 4. Propose APPROVE-mode remediation to deactivate unused key
        String planRes = mockMvc.perform(post("/api/v1/remediations")
                        .header("Authorization", "Bearer " + analystToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "identityId": "%s",
                                  "actionType": "DEACTIVATE_UNUSED_ACCESS_KEY",
                                  "operationalMode": "APPROVE",
                                  "title": "Deactivate unused AKIAUNUSED99",
                                  "rationale": "Key has never been used",
                                  "targetParameters": {"accessKeyId": "AKIAUNUSED99"}
                                }
                                """.formatted(identityId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING_APPROVAL"))
                .andExpect(jsonPath("$.destructiveAction").value(true))
                .andReturn().getResponse().getContentAsString();
        String planId = objectMapper.readTree(planRes).get("id").asText();

        // Dashboard reflects 1 pending approval
        mockMvc.perform(get("/api/v1/dashboard/summary")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pendingApprovals").value(1));

        // 5. Approval Authorization: SECURITY_ANALYST cannot approve (403)
        mockMvc.perform(post("/api/v1/remediations/" + planId + "/approve")
                        .header("Authorization", "Bearer " + analystToken))
                .andExpect(status().isForbidden());

        // APPROVER approves bound plan
        mockMvc.perform(post("/api/v1/remediations/" + planId + "/approve")
                        .header("Authorization", "Bearer " + approverToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"comments\":\"Approved for deactivation\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"))
                .andExpect(jsonPath("$.approvals[0].boundActionType").value("DEACTIVATE_UNUSED_ACCESS_KEY"));

        // 6. Execution Authorization: APPROVER cannot execute (403)
        mockMvc.perform(post("/api/v1/remediations/" + planId + "/execute")
                        .header("Authorization", "Bearer " + approverToken))
                .andExpect(status().isForbidden());

        // Mock AWS IAM client for UpdateAccessKey + ListAccessKeys post-execution verification
        IamClient mockIam = mock(IamClient.class);
        when(iamClientFactory.createClient(any())).thenReturn(mockIam);
        when(mockIam.updateAccessKey(any(UpdateAccessKeyRequest.class)))
                .thenReturn(UpdateAccessKeyResponse.builder().build());
        when(mockIam.listAccessKeys(any(ListAccessKeysRequest.class)))
                .thenReturn(ListAccessKeysResponse.builder()
                        .accessKeyMetadata(AccessKeyMetadata.builder()
                                .accessKeyId("AKIAUNUSED99")
                                .status(StatusType.INACTIVE)
                                .build())
                        .build());

        // ADMIN executes with idempotency key
        String exec1 = mockMvc.perform(post("/api/v1/remediations/" + planId + "/execute")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idempotencyKey\":\"idem-p6-1\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SUCCEEDED"))
                .andExpect(jsonPath("$.verificationStatus").value("VERIFIED"))
                .andReturn().getResponse().getContentAsString();

        // Idempotent retry returns same execution ID
        String exec2 = mockMvc.perform(post("/api/v1/remediations/" + planId + "/execute")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"idempotencyKey\":\"idem-p6-1\"}"))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(objectMapper.readTree(exec1).get("id").asText())
                .isEqualTo(objectMapper.readTree(exec2).get("id").asText());

        // 7. Stale-plan rejection: create a new plan, then re-scan identity, then attempt to approve -> 409 STALE_REMEDIATION_PLAN
        String stalePlanRes = mockMvc.perform(post("/api/v1/remediations")
                        .header("Authorization", "Bearer " + analystToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "identityId": "%s",
                                  "actionType": "REVIEW_BROAD_TRUST",
                                  "operationalMode": "APPROVE",
                                  "title": "Plan that will go stale",
                                  "rationale": "Testing stale detection"
                                }
                                """.formatted(identityId)))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        String stalePlanId = objectMapper.readTree(stalePlanRes).get("id").asText();

        Thread.sleep(20); // Ensure new lastObservedAt timestamp > snapshotObservedAt
        mockMvc.perform(post("/api/v1/accounts/" + accountId + "/scans")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isAccepted());

        mockMvc.perform(post("/api/v1/remediations/" + stalePlanId + "/approve")
                        .header("Authorization", "Bearer " + approverToken))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("STALE_REMEDIATION_PLAN"));
    }

    private String createUserAndLogin(UUID orgId, String email, Role role) throws Exception {
        User user = new User();
        user.setEmail(email);
        user.setFullName(role.name() + " User");
        user.setPasswordHash(passwordEncoder.encode("StrongPassword123!"));
        user = userRepository.save(user);

        OrganizationMembership m = new OrganizationMembership();
        m.setOrganization(organizationRepository.findById(orgId).orElseThrow());
        m.setUser(user);
        m.setRole(role);
        membershipRepository.save(m);

        String loginRes = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email": "%s", "password": "StrongPassword123!"}
                                """.formatted(email)))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(loginRes).get("accessToken").asText();
    }
}

