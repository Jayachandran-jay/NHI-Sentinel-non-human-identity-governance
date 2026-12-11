package com.nhisentinel.connector;

import com.nhisentinel.remediation.entity.RemediationActionType;

import java.util.List;
import java.util.Map;

public interface CloudRemediationExecutor {

    record ExecutionContext(
            CloudProvider provider,
            String accountIdentifier,
            String roleArn,
            String externalId,
            String region,
            String nativeIdentityId,
            String displayName,
            RemediationActionType actionType,
            Map<String, Object> targetParameters
    ) {}

    record ExecutionOutcome(
            boolean success,
            String verificationStatus,
            String verificationDetails,
            List<String> logs,
            String errorMessage
    ) {}

    CloudProvider provider();
    ExecutionOutcome execute(ExecutionContext context);
}

