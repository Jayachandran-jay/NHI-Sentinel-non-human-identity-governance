package com.nhisentinel.connector.aws;

import org.springframework.stereotype.Component;
import software.amazon.awssdk.auth.credentials.AwsSessionCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.iam.IamClient;

@Component
public class DefaultAwsIamClientFactory implements AwsIamClientFactory {

    @Override
    public IamClient createClient(AwsSessionCredentials sessionCredentials) {
        return IamClient.builder()
                .region(Region.AWS_GLOBAL)
                .credentialsProvider(StaticCredentialsProvider.create(sessionCredentials))
                .build();
    }
}

