package com.nhisentinel.connector.aws.demo;

import com.nhisentinel.connector.CloudConnectionValidator;
import com.nhisentinel.connector.CloudProvider;
import com.nhisentinel.connector.ConnectionValidationRequest;
import com.nhisentinel.connector.ConnectionValidationResult;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

@Component
@Profile("demo")
public class SandboxDemoAwsConnectionValidator implements CloudConnectionValidator {

    @Override
    public CloudProvider provider() {
        return CloudProvider.AWS;
    }

    @Override
    public ConnectionValidationResult validate(ConnectionValidationRequest request) {
        return new ConnectionValidationResult(
                true,
                request.expectedAccountIdentifier(),
                "arn:aws:sts::" + request.expectedAccountIdentifier() + ":assumed-role/NHISentinelSandboxDemo/demo-session",
                null,
                "[SANDBOX DEMO MODE] Simulated STS AssumeRole and GetCallerIdentity verified for account "
                        + request.expectedAccountIdentifier()
        );
    }
}

