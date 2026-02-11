package com.zeotap.fanout.sink;

import com.zeotap.fanout.config.RetryConfig;
import com.zeotap.fanout.config.SinkConfig;

/**
 * Kafka-like publish: high throughput, rate-limited.
 */
public final class MessageQueueSink extends AbstractSink {

    public MessageQueueSink(SinkConfig config, RetryConfig retryConfig, DeadLetterQueue dlq) {
        super("messageQueue", config, retryConfig, dlq);
    }

    @Override
    protected void doSend(Object payload) {
        simulateLatency();
    }
}
