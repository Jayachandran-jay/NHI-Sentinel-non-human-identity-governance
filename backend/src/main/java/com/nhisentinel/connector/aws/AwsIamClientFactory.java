package com.nhisentinel.connector.aws;

import software.amazon.awssdk.auth.credentials.AwsSessionCredentials;
import software.amazon.awssdk.services.iam.IamClient;

public interface AwsIamClientFactory {
    IamClient createClient(AwsSessionCredentials sessionCredentials);
}

