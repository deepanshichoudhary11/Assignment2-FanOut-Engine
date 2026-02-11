package com.zeotap.fanout.sink;

import com.zeotap.fanout.config.RetryConfig;
import com.zeotap.fanout.config.SinkConfig;

/**
 * Simulates HTTP/2 POST: rate-limited, with configurable latency.
 */
public final class RestApiSink extends AbstractSink {

    public RestApiSink(SinkConfig config, RetryConfig retryConfig, DeadLetterQueue dlq) {
        super("restApi", config, retryConfig, dlq);
    }

    @Override
    protected void doSend(Object payload) {
        simulateLatency();
        // Simulate occasional failure for retry/DLQ (e.g. 0.1% failure)
        if (Math.random() < 0.001) throw new RuntimeException("Simulated 503");
    }
}
