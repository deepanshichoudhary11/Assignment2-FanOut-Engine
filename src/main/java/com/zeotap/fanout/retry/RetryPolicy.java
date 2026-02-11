package com.zeotap.fanout.retry;

import com.zeotap.fanout.config.RetryConfig;

/**
 * Exponential backoff: delay = min(initial * multiplier^attempt, maxBackoff).
 * Simple circuit-breaker-like: after maxAttempts we give up and report failure.
 */
public final class RetryPolicy {
    private final int maxAttempts;
    private final long initialBackoffMs;
    private final long maxBackoffMs;
    private final double backoffMultiplier;

    public RetryPolicy(RetryConfig config) {
        this.maxAttempts = config.getMaxAttempts();
        this.initialBackoffMs = config.getInitialBackoffMs();
        this.maxBackoffMs = config.getMaxBackoffMs();
        this.backoffMultiplier = config.getBackoffMultiplier();
    }

    public int getMaxAttempts() {
        return maxAttempts;
    }

    public long backoffMsForAttempt(int attempt) {
        if (attempt <= 0) return 0;
        long delay = (long) (initialBackoffMs * Math.pow(backoffMultiplier, attempt - 1));
        return Math.min(delay, maxBackoffMs);
    }

    public void sleepForAttempt(int attempt) throws InterruptedException {
        long ms = backoffMsForAttempt(attempt);
        if (ms > 0) {
            Thread.sleep(ms);
        }
    }
}
