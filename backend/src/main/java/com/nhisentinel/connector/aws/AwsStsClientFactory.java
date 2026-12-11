package com.nhisentinel.connector.aws;

import software.amazon.awssdk.auth.credentials.AwsSessionCredentials;
import software.amazon.awssdk.services.sts.StsClient;

public interface AwsStsClientFactory {
    StsClient createBaseClient(String region);
    StsClient createSessionClient(String region, AwsSessionCredentials sessionCredentials);
}

