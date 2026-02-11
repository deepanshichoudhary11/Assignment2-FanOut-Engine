package com.zeotap.fanout.orchestrator;

import com.zeotap.fanout.metrics.GlobalMetrics;
import com.zeotap.fanout.sink.Sink;

import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Lifecycle-aware metrics: prints every N seconds only while state is RUNNING.
 * When state becomes COMPLETED (or SHUTTING_DOWN), prints FINAL METRICS once and exits.
 * Throughput is delta records in the last N-second window (no repeated 0.0 after completion).
 */
public final class MetricsReporter implements Runnable {

    private final GlobalMetrics globalMetrics;
    private final List<Sink> sinks;
    private final int intervalSeconds;
    private final AtomicReference<EngineState> stateRef;

    public MetricsReporter(GlobalMetrics globalMetrics, List<Sink> sinks, int intervalSeconds,
                           AtomicReference<EngineState> stateRef) {
        this.globalMetrics = globalMetrics;
        this.sinks = sinks;
        this.intervalSeconds = Math.max(1, intervalSeconds);
        this.stateRef = stateRef;
    }

    @Override
    public void run() {
        while (stateRef.get() == EngineState.RUNNING) {
            try {
                Thread.sleep(intervalSeconds * 1000L);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
            if (stateRef.get() != EngineState.RUNNING) break;
            printSnapshot();
        }
        // Processing finished: print final metrics once and exit (no further ticks).
        printFinalMetrics();
    }

    private void printSnapshot() {
        long total = globalMetrics.getTotalRead();
        double rps = globalMetrics.getRecordsPerSecondSinceLastReport();
        globalMetrics.snapshotForThroughput();

        StringBuilder sb = new StringBuilder();
        sb.append("\n--- Metrics --- Total read: ").append(total)
                .append(" | Records/sec: ").append(String.format("%.1f", rps));
        for (Sink sink : sinks) {
            var m = sink.getMetrics();
            sb.append(" | ").append(m.getSinkName())
                    .append("(ok=").append(m.getSuccess())
                    .append(", fail=").append(m.getFailure()).append(")");
        }
        sb.append("\n");
        System.out.print(sb);
    }

    private void printFinalMetrics() {
        long total = globalMetrics.getTotalRead();
        double rps = globalMetrics.getRecordsPerSecondSinceLastReport();
        globalMetrics.snapshotForThroughput();

        StringBuilder sb = new StringBuilder();
        sb.append("\n--- FINAL METRICS --- Total read: ").append(total)
                .append(" | Records/sec (last window): ").append(String.format("%.1f", rps));
        for (Sink sink : sinks) {
            var m = sink.getMetrics();
            sb.append(" | ").append(m.getSinkName())
                    .append("(ok=").append(m.getSuccess())
                    .append(", fail=").append(m.getFailure()).append(")");
        }
        sb.append("\n");
        System.out.print(sb);
    }
}
