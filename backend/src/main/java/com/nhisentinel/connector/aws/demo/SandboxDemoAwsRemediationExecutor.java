package com.nhisentinel.connector.aws.demo;

import com.nhisentinel.connector.CloudProvider;
import com.nhisentinel.connector.CloudRemediationExecutor;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@Profile("demo")
public class SandboxDemoAwsRemediationExecutor implements CloudRemediationExecutor {

    @Override
    public CloudProvider provider() {
        return CloudProvider.AWS;
    }

    @Override
    public ExecutionOutcome execute(ExecutionContext context) {
        return new ExecutionOutcome(
                true,
                "VERIFIED",
                "[SANDBOX DEMO MODE] Simulated AWS remediation " + context.actionType()
                        + " completed and post-execution verified for " + context.displayName(),
                List.of(
                        "[SANDBOX DEMO MODE] Preconditions verified for " + context.nativeIdentityId(),
                        "[SANDBOX DEMO MODE] Executed " + context.actionType(),
                        "[SANDBOX DEMO MODE] Post-execution verification succeeded"
                ),
                null
        );
    }
}

