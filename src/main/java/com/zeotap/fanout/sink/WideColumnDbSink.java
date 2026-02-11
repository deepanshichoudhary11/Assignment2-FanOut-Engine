package com.zeotap.fanout.sink;

import com.zeotap.fanout.config.RetryConfig;
import com.zeotap.fanout.config.SinkConfig;

import java.util.Map;

/**
 * Async upsert simulation for wide-column DB; accepts Map payload.
 */
public final class WideColumnDbSink extends AbstractSink {

    public WideColumnDbSink(SinkConfig config, RetryConfig retryConfig, DeadLetterQueue dlq) {
        super("wideColumnDb", config, retryConfig, dlq);
    }

    @Override
    protected void doSend(Object payload) {
        simulateLatency();
        if (!(payload instanceof Map)) {
            throw new IllegalArgumentException("WideColumnDb expects Map payload");
        }
    }
}
