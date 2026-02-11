package com.zeotap.fanout.sink;

import com.zeotap.fanout.config.RetryConfig;
import com.zeotap.fanout.config.SinkConfig;

/**
 * Simulates gRPC streaming: low latency, rate-limited.
 */
public final class GrpcSink extends AbstractSink {

    public GrpcSink(SinkConfig config, RetryConfig retryConfig, DeadLetterQueue dlq) {
        super("grpc", config, retryConfig, dlq);
    }

    @Override
    protected void doSend(Object payload) {
        simulateLatency();
        if (payload instanceof byte[] bytes && bytes.length > 10_000) {
            throw new RuntimeException("Simulated gRPC message too large");
        }
    }
}
