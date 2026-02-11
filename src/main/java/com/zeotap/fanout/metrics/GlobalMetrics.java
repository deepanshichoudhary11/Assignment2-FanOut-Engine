package com.zeotap.fanout.metrics;

import java.util.concurrent.atomic.AtomicLong;

/**
 * Global ingestion metrics: total records read and last report time for throughput.
 */
public final class GlobalMetrics {
    private final AtomicLong totalRead = new AtomicLong(0);
    private volatile long lastReportTimeNanos = System.nanoTime();
    private volatile long lastReportTotal = 0;

    public long incrementAndGetRead() {
        return totalRead.incrementAndGet();
    }

    public long getTotalRead() {
        return totalRead.get();
    }

    public void snapshotForThroughput() {
        lastReportTimeNanos = System.nanoTime();
        lastReportTotal = totalRead.get();
    }

    public long getLastReportTotal() {
        return lastReportTotal;
    }

    public long getLastReportTimeNanos() {
        return lastReportTimeNanos;
    }

    /** Records per second since last snapshot. */
    public double getRecordsPerSecondSinceLastReport() {
        long elapsedNanos = System.nanoTime() - lastReportTimeNanos;
        if (elapsedNanos <= 0) return 0;
        long delta = totalRead.get() - lastReportTotal;
        return delta * 1_000_000_000.0 / elapsedNanos;
    }
}
