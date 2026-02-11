package com.zeotap.fanout.metrics;

import java.util.concurrent.atomic.AtomicLong;

/**
 * Per-sink counters: every record is either success or failure (zero data loss).
 */
public final class SinkMetrics {
    private final String sinkName;
    private final AtomicLong success = new AtomicLong(0);
    private final AtomicLong failure = new AtomicLong(0);

    public SinkMetrics(String sinkName) {
        this.sinkName = sinkName;
    }

    public String getSinkName() {
        return sinkName;
    }

    public long getSuccess() {
        return success.get();
    }

    public long getFailure() {
        return failure.get();
    }

    public void recordSuccess() {
        success.incrementAndGet();
    }

    public void recordFailure() {
        failure.incrementAndGet();
    }
}
