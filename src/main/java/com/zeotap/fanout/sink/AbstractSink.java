package com.zeotap.fanout.sink;

import com.google.common.util.concurrent.RateLimiter;
import com.zeotap.fanout.config.RetryConfig;
import com.zeotap.fanout.config.SinkConfig;
import com.zeotap.fanout.metrics.SinkMetrics;
import com.zeotap.fanout.retry.RetryPolicy;

/**
 * Base: rate limit, retry with exponential backoff, DLQ on permanent failure.
 */
public abstract class AbstractSink implements Sink {

    protected final String sinkName;
    protected final SinkMetrics metrics;
    protected final RateLimiter rateLimiter;
    protected final RetryPolicy retryPolicy;
    protected final int simulatedLatencyMs;
    protected final DeadLetterQueue dlq;

    protected AbstractSink(String sinkName, SinkConfig config, RetryConfig retryConfig, DeadLetterQueue dlq) {
        this.sinkName = sinkName;
        this.metrics = new SinkMetrics(sinkName);
        this.rateLimiter = RateLimiter.create(config.getRateLimitPerSecond());
        this.retryPolicy = new RetryPolicy(retryConfig);
        this.simulatedLatencyMs = Math.max(0, config.getSimulatedLatencyMs());
        this.dlq = dlq;
    }

    @Override
    public String name() {
        return sinkName;
    }

    @Override
    public void send(Object payload, String rawLine) {
        rateLimiter.acquire();
        int attempts = 0;
        while (attempts <= retryPolicy.getMaxAttempts()) {
            try {
                doSend(payload);
                metrics.recordSuccess();
                return;
            } catch (Exception e) {
                attempts++;
                if (attempts > retryPolicy.getMaxAttempts()) {
                    metrics.recordFailure();
                    if (dlq != null) dlq.offer(rawLine);
                    return;
                }
                try {
                    retryPolicy.sleepForAttempt(attempts);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    metrics.recordFailure();
                    if (dlq != null) dlq.offer(rawLine);
                    return;
                }
            }
        }
    }

    /** Simulate network/storage latency. */
    protected void simulateLatency() {
        if (simulatedLatencyMs > 0) {
            try {
                Thread.sleep(simulatedLatencyMs);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new RuntimeException(e);
            }
        }
    }

    @Override
    public SinkMetrics getMetrics() {
        return metrics;
    }

    /** Sink-specific send implementation. */
    protected abstract void doSend(Object payload);
}
