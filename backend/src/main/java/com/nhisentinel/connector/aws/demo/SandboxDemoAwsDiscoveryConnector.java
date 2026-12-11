package com.nhisentinel.connector.aws.demo;

import com.nhisentinel.connector.*;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

@Component
@Profile("demo")
public class SandboxDemoAwsDiscoveryConnector implements CloudIdentityDiscoveryConnector {

    @Override
    public CloudProvider provider() {
        return CloudProvider.AWS;
    }

    @Override
    public DiscoveryBatchResult discover(ConnectionValidationRequest config) {
        String acct = config.expectedAccountIdentifier();
        Instant now = Instant.now();

        List<DiscoveredIdentityRecord> identities = List.of(
                // 1. Critical escalated identity: unowned prod admin + 195d unused key + missing telemetry
                new DiscoveredIdentityRecord(
                        CloudProvider.AWS,
                        "arn:aws:iam::" + acct + ":user/unowned-prod-admin",
                        "IAM_USER",
                        "unowned-prod-admin",
                        "arn:aws:iam::" + acct + ":user/unowned-prod-admin",
                        "/",
                        now.minus(195, ChronoUnit.DAYS),
                        null,
                        List.of(Map.of("policyName", "AdministratorAccess", "policyArn", "arn:aws:iam::aws:policy/AdministratorAccess")),
                        List.of(),
                        List.of(Map.of(
                                "accessKeyId", "AKIADEMOUNUSED01",
                                "status", "Active",
                                "createDate", now.minus(195, ChronoUnit.DAYS).toString()
                        )),
                        List.of(),
                        Map.of("Environment", "production"),
                        Map.of("userId", "AIDADEMO01", "connectorMode", "SANDBOX_DEMO")
                ),
                // 2. Broad wildcard trust policy + PowerUserAccess + CI/CD inferred ownership
                new DiscoveredIdentityRecord(
                        CloudProvider.AWS,
                        "arn:aws:iam::" + acct + ":role/ci-deploy-broad-role",
                        "IAM_ROLE",
                        "ci-deploy-broad-role",
                        "arn:aws:iam::" + acct + ":role/ci-deploy-broad-role",
                        "/",
                        now.minus(120, ChronoUnit.DAYS),
                        "{\"Version\":\"2012-10-17\",\"Statement\":[{\"Effect\":\"Allow\",\"Principal\":\"*\",\"Action\":\"sts:AssumeRole\"}]}",
                        List.of(Map.of("policyName", "PowerUserAccess", "policyArn", "arn:aws:iam::aws:policy/PowerUserAccess")),
                        List.of(),
                        List.of(),
                        List.of(),
                        Map.of("Team", "DevOps", "Application", "github-deploy-pipeline"),
                        Map.of("roleId", "AROADEMO02", "roleLastUsedDate", now.minus(3, ChronoUnit.DAYS).toString(), "roleLastUsedRegion", "us-east-1", "connectorMode", "SANDBOX_DEMO")
                ),
                // 3. Inactive candidate + 115d access key
                new DiscoveredIdentityRecord(
                        CloudProvider.AWS,
                        "arn:aws:iam::" + acct + ":user/legacy-etl-bot",
                        "IAM_USER",
                        "legacy-etl-bot",
                        "arn:aws:iam::" + acct + ":user/legacy-etl-bot",
                        "/",
                        now.minus(140, ChronoUnit.DAYS),
                        null,
                        List.of(),
                        List.of(Map.of("policyName", "S3DataExportInline")),
                        List.of(Map.of(
                                "accessKeyId", "AKIADEMOSTALE02",
                                "status", "Active",
                                "createDate", now.minus(115, ChronoUnit.DAYS).toString(),
                                "lastUsedDate", now.minus(105, ChronoUnit.DAYS).toString(),
                                "lastUsedService", "s3",
                                "lastUsedRegion", "us-east-1"
                        )),
                        List.of(),
                        Map.of("Owner", "Data Engineering"),
                        Map.of("userId", "AIDADEMO03", "connectorMode", "SANDBOX_DEMO")
                ),
                // 4. Workload-associated EC2 role, active & scoped
                new DiscoveredIdentityRecord(
                        CloudProvider.AWS,
                        "arn:aws:iam::" + acct + ":role/payments-api-worker",
                        "IAM_ROLE",
                        "payments-api-worker",
                        "arn:aws:iam::" + acct + ":role/payments-api-worker",
                        "/",
                        now.minus(45, ChronoUnit.DAYS),
                        "{\"Version\":\"2012-10-17\",\"Statement\":[{\"Effect\":\"Allow\",\"Principal\":{\"Service\":\"ec2.amazonaws.com\"},\"Action\":\"sts:AssumeRole\"}]}",
                        List.of(Map.of("policyName", "AmazonS3ReadOnlyAccess", "policyArn", "arn:aws:iam::aws:policy/AmazonS3ReadOnlyAccess")),
                        List.of(),
                        List.of(),
                        List.of("arn:aws:iam::" + acct + ":instance-profile/payments-api-profile"),
                        Map.of("Application", "payments-api", "Owner", "Payments Team", "OwnerEmail", "payments@demo.local"),
                        Map.of("roleId", "AROADEMO04", "roleLastUsedDate", now.minus(2, ChronoUnit.DAYS).toString(), "roleLastUsedRegion", "us-east-1", "connectorMode", "SANDBOX_DEMO")
                ),
                // 5. AWS Service-Linked Role
                new DiscoveredIdentityRecord(
                        CloudProvider.AWS,
                        "arn:aws:iam::" + acct + ":role/aws-service-role/ecs.amazonaws.com/AWSServiceRoleForECS",
                        "SERVICE_LINKED_ROLE",
                        "AWSServiceRoleForECS",
                        "arn:aws:iam::" + acct + ":role/aws-service-role/ecs.amazonaws.com/AWSServiceRoleForECS",
                        "/aws-service-role/ecs.amazonaws.com/",
                        now.minus(60, ChronoUnit.DAYS),
                        "{\"Version\":\"2012-10-17\",\"Statement\":[{\"Effect\":\"Allow\",\"Principal\":{\"Service\":\"ecs.amazonaws.com\"},\"Action\":\"sts:AssumeRole\"}]}",
                        List.of(Map.of("policyName", "AmazonECSServiceRolePolicy", "policyArn", "arn:aws:iam::aws:policy/aws-service-role/AmazonECSServiceRolePolicy")),
                        List.of(),
                        List.of(),
                        List.of(),
                        Map.of(),
                        Map.of("roleId", "AROADEMO05", "roleLastUsedDate", now.minus(1, ChronoUnit.DAYS).toString(), "roleLastUsedRegion", "us-east-1", "connectorMode", "SANDBOX_DEMO")
                )
        );

        return new DiscoveryBatchResult(identities, false, List.of("SANDBOX_DEMO_MODE: Simulated AWS IAM inventory for demonstration"));
    }
}

