package com.nhisentinel.connector.aws;

import com.nhisentinel.connector.ConnectionValidationRequest;
import com.nhisentinel.connector.ConnectionValidationResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import software.amazon.awssdk.awscore.exception.AwsErrorDetails;
import software.amazon.awssdk.services.sts.StsClient;
import software.amazon.awssdk.services.sts.model.AssumeRoleRequest;
import software.amazon.awssdk.services.sts.model.AssumeRoleResponse;
import software.amazon.awssdk.services.sts.model.Credentials;
import software.amazon.awssdk.services.sts.model.GetCallerIdentityResponse;
import software.amazon.awssdk.services.sts.model.StsException;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AwsStsConnectionValidatorTest {

    @Mock
    private AwsStsClientFactory stsClientFactory;

    @Mock
    private StsClient baseClient;

    @Mock
    private StsClient sessionClient;

    @Test
    void validateReturnsSuccessWhenAccountMatches() {
        when(stsClientFactory.createBaseClient("us-east-1")).thenReturn(baseClient);
        when(baseClient.assumeRole(any(AssumeRoleRequest.class))).thenReturn(
                AssumeRoleResponse.builder()
                        .credentials(Credentials.builder()
                                .accessKeyId("ASIAEXAMPLEKEY")
                                .secretAccessKey("secret")
                                .sessionToken("token")
                                .expiration(Instant.now().plusSeconds(900))
                                .build())
                        .build()
        );
        when(stsClientFactory.createSessionClient(eq("us-east-1"), any())).thenReturn(sessionClient);
        when(sessionClient.getCallerIdentity()).thenReturn(
                GetCallerIdentityResponse.builder()
                        .account("123456789012")
                        .arn("arn:aws:sts::123456789012:assumed-role/NHISentinelReadOnly/nhi-sentinel-validation")
                        .build()
        );

        var validator = new AwsStsConnectionValidator(stsClientFactory);
        ConnectionValidationResult result = validator.validate(new ConnectionValidationRequest(
                "123456789012",
                "arn:aws:iam::123456789012:role/NHISentinelReadOnly",
                "ext-id-12345678",
                "us-east-1"
        ));

        assertThat(result.valid()).isTrue();
        assertThat(result.verifiedAccountId()).isEqualTo("123456789012");
        assertThat(result.errorCode()).isNull();
    }

    @Test
    void validateFailsOnAccountIdMismatch() {
        when(stsClientFactory.createBaseClient("us-east-1")).thenReturn(baseClient);
        when(baseClient.assumeRole(any(AssumeRoleRequest.class))).thenReturn(
                AssumeRoleResponse.builder()
                        .credentials(Credentials.builder()
                                .accessKeyId("ASIAEXAMPLEKEY")
                                .secretAccessKey("secret")
                                .sessionToken("token")
                                .expiration(Instant.now().plusSeconds(900))
                                .build())
                        .build()
        );
        when(stsClientFactory.createSessionClient(eq("us-east-1"), any())).thenReturn(sessionClient);
        when(sessionClient.getCallerIdentity()).thenReturn(
                GetCallerIdentityResponse.builder()
                        .account("999999999999")
                        .arn("arn:aws:sts::999999999999:assumed-role/Other/session")
                        .build()
        );

        var validator = new AwsStsConnectionValidator(stsClientFactory);
        ConnectionValidationResult result = validator.validate(new ConnectionValidationRequest(
                "123456789012",
                "arn:aws:iam::123456789012:role/NHISentinelReadOnly",
                "ext-id-12345678",
                "us-east-1"
        ));

        assertThat(result.valid()).isFalse();
        assertThat(result.errorCode()).isEqualTo("ACCOUNT_ID_MISMATCH");
    }

    @Test
    void validateHandlesStsAccessDeniedCleanly() {
        when(stsClientFactory.createBaseClient("us-east-1")).thenReturn(baseClient);
        when(baseClient.assumeRole(any(AssumeRoleRequest.class))).thenThrow(
                StsException.builder()
                        .message("Not authorized")
                        .awsErrorDetails(AwsErrorDetails.builder()
                                .errorCode("AccessDenied")
                                .errorMessage("User is not authorized to perform sts:AssumeRole")
                                .build())
                        .build()
        );

        var validator = new AwsStsConnectionValidator(stsClientFactory);
        ConnectionValidationResult result = validator.validate(new ConnectionValidationRequest(
                "123456789012",
                "arn:aws:iam::123456789012:role/NHISentinelReadOnly",
                "ext-id-12345678",
                "us-east-1"
        ));

        assertThat(result.valid()).isFalse();
        assertThat(result.errorCode()).isEqualTo("AccessDenied");
    }
}

