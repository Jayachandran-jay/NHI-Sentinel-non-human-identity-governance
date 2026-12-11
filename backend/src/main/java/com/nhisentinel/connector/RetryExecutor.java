package com.nhisentinel.connector;

import software.amazon.awssdk.awscore.exception.AwsServiceException;
import software.amazon.awssdk.core.exception.SdkClientException;

import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Supplier;

public final class RetryExecutor {

    private final int maxAttempts;
    private final long baseDelayMs;

    public RetryExecutor(int maxAttempts, long baseDelayMs) {
        this.maxAttempts = maxAttempts;
        this.baseDelayMs = baseDelayMs;
    }

    public <T> T execute(Supplier<T> action) {
        int attempt = 0;
        while (true) {
            attempt++;
            try {
                return action.get();
            } catch (RuntimeException ex) {
                if (attempt >= maxAttempts || !isRetryable(ex)) {
                    throw ex;
                }
                long backoff = baseDelayMs * (1L << (attempt - 1));
                long jitter = ThreadLocalRandom.current().nextLong(0, Math.max(10L, backoff / 2));
                sleepQuietly(backoff + jitter);
            }
        }
    }

    private boolean isRetryable(RuntimeException ex) {
        if (ex instanceof AwsServiceException awsEx) {
            int status = awsEx.statusCode();
            String code = awsEx.awsErrorDetails() != null ? awsEx.awsErrorDetails().errorCode() : "";
            return status == 429 || status >= 500
                    || "Throttling".equalsIgnoreCase(code)
                    || "ThrottlingException".equalsIgnoreCase(code)
                    || "TooManyRequestsException".equalsIgnoreCase(code)
                    || "RequestLimitExceeded".equalsIgnoreCase(code);
        }
        return ex instanceof SdkClientException;
    }

    private void sleepQuietly(long millis) {
        if (millis <= 0) return;
        try {
            Thread.sleep(millis);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Interrupted during retry backoff", ie);
        }
    }
}

