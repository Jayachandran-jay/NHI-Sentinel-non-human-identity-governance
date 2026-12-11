package com.nhisentinel.connector.aws;

import com.nhisentinel.connector.CloudConnectionValidator;
import com.nhisentinel.connector.CloudProvider;
import com.nhisentinel.connector.ConnectionValidationRequest;
import com.nhisentinel.connector.ConnectionValidationResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.auth.credentials.AwsSessionCredentials;
import software.amazon.awssdk.core.exception.SdkClientException;
import software.amazon.awssdk.services.sts.StsClient;
import software.amazon.awssdk.services.sts.model.AssumeRoleRequest;
import software.amazon.awssdk.services.sts.model.AssumeRoleResponse;
import software.amazon.awssdk.services.sts.model.Credentials;
import software.amazon.awssdk.services.sts.model.GetCallerIdentityResponse;
import software.amazon.awssdk.services.sts.model.StsException;

@Component
@Profile("!demo")
public class AwsStsConnectionValidator implements CloudConnectionValidator {

    private static final Logger log = LoggerFactory.getLogger(AwsStsConnectionValidator.class);

    private final AwsStsClientFactory stsClientFactory;

    public AwsStsConnectionValidator(AwsStsClientFactory stsClientFactory) {
        this.stsClientFactory = stsClientFactory;
    }

    @Override
    public CloudProvider provider() {
        return CloudProvider.AWS;
    }

    @Override
    public ConnectionValidationResult validate(ConnectionValidationRequest request) {
        String region = (request.region() == null || request.region().isBlank()) ? "us-east-1" : request.region().trim();

        try (StsClient baseClient = stsClientFactory.createBaseClient(region)) {
            AssumeRoleRequest assumeRoleRequest = AssumeRoleRequest.builder()
                    .roleArn(request.roleArn())
                    .externalId(request.externalId())
                    .roleSessionName("nhi-sentinel-validation")
                    .durationSeconds(900)
                    .build();

            AssumeRoleResponse assumeRoleResponse = baseClient.assumeRole(assumeRoleRequest);
            Credentials creds = assumeRoleResponse.credentials();

            AwsSessionCredentials sessionCredentials = AwsSessionCredentials.create(
                    creds.accessKeyId(),
                    creds.secretAccessKey(),
                    creds.sessionToken()
            );

            try (StsClient sessionClient = stsClientFactory.createSessionClient(region, sessionCredentials)) {
                GetCallerIdentityResponse identity = sessionClient.getCallerIdentity();
                String actualAccountId = identity.account();

                if (!request.expectedAccountIdentifier().equals(actualAccountId)) {
                    log.warn("AWS account ID mismatch: expected={}, actual={}",
                            request.expectedAccountIdentifier(), actualAccountId);
                    return ConnectionValidationResult.failure(
                            "ACCOUNT_ID_MISMATCH",
                            "Assumed role resolved to AWS account " + actualAccountId
                                    + " which does not match expected account " + request.expectedAccountIdentifier()
                    );
                }

                return ConnectionValidationResult.success(actualAccountId, identity.arn());
            }
        } catch (StsException ex) {
            String awsCode = ex.awsErrorDetails() != null ? ex.awsErrorDetails().errorCode() : "STS_ERROR";
            log.warn("AWS STS validation failed with code {}: {}", awsCode, ex.getMessage());
            return ConnectionValidationResult.failure(
                    awsCode,
                    "AWS STS rejected AssumeRole: " + (ex.awsErrorDetails() != null ? ex.awsErrorDetails().errorMessage() : ex.getMessage())
            );
        } catch (SdkClientException ex) {
            log.warn("AWS SDK client error during validation: {}", ex.getMessage());
            return ConnectionValidationResult.failure(
                    "AWS_CLIENT_ERROR",
                    "Unable to reach AWS STS or load host credentials: " + ex.getMessage()
            );
        }
    }
}

