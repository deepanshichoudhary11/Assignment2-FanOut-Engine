package com.zeotap.fanout;

import com.zeotap.fanout.config.ConfigLoader;
import com.zeotap.fanout.config.EngineConfig;
import com.zeotap.fanout.orchestrator.EngineState;
import com.zeotap.fanout.orchestrator.MetricsReporter;
import com.zeotap.fanout.orchestrator.Orchestrator;

import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Entry point: load config, run orchestrator and lifecycle-aware metrics reporter, then exit.
 * State is COMPLETED when producer and all sink work finish; reporter prints final metrics once and stops; JVM exits.
 */
public final class FanOutEngineMain {

    public static void main(String[] args) {
        EngineConfig config = args.length > 0 ? ConfigLoader.loadFromPath(args[0]) : ConfigLoader.load();
        AtomicReference<EngineState> stateRef = new AtomicReference<>(EngineState.RUNNING);

        Orchestrator orchestrator = new Orchestrator(config, stateRef);
        int interval = config.getMetrics() != null ? config.getMetrics().getReportIntervalSeconds() : 5;
        MetricsReporter reporter = new MetricsReporter(
                orchestrator.getGlobalMetrics(),
                orchestrator.getSinks(),
                interval,
                stateRef);

        // Daemon so JVM can exit if main is interrupted; normal path uses graceful shutdown below.
        try (var executor = Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "metrics-reporter");
            t.setDaemon(true);
            return t;
        })) {
            executor.submit(reporter);
            orchestrator.run();
            // Orchestrator set COMPLETED; reporter will wake, print final metrics, and exit.
            executor.shutdown();
            if (!executor.awaitTermination(15, TimeUnit.SECONDS)) {
                executor.shutdownNow();
                executor.awaitTermination(5, TimeUnit.SECONDS);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        System.out.println("Engine finished.");
    }
}
