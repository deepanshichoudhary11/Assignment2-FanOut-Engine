package com.zeotap.fanout.orchestrator;

import com.zeotap.fanout.config.EngineConfig;
import com.zeotap.fanout.config.InputConfig;
import com.zeotap.fanout.config.SinkConfig;
import com.zeotap.fanout.orchestrator.EngineState;
import com.zeotap.fanout.sink.Sink;
import com.zeotap.fanout.sink.SinkRegistry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class OrchestratorIntegrationTest {

    @TempDir
    Path tempDir;

    @Test
    void configCreatesOnlyEnabledSinks() {
        EngineConfig config = new EngineConfig();
        config.setInput(new InputConfig());
        config.setRetry(new com.zeotap.fanout.config.RetryConfig());
        config.setDlq(new com.zeotap.fanout.config.DlqConfig());
        SinkConfig on = new SinkConfig();
        on.setEnabled(true);
        SinkConfig off = new SinkConfig();
        off.setEnabled(false);
        config.setSinks(Map.of(
                "restApi", on,
                "grpc", off,
                "messageQueue", on));
        List<Sink> sinks = SinkRegistry.createSinks(config);
        assertEquals(2, sinks.size());
        assertTrue(sinks.stream().anyMatch(s -> s.name().equals("restApi")));
        assertTrue(sinks.stream().anyMatch(s -> s.name().equals("messageQueue")));
    }

    @Test
    void orchestratorProcessesCsvAndUpdatesMetrics() throws Exception {
        Path csv = tempDir.resolve("sample.csv");
        Files.writeString(csv, "id,name\n1,alice\n2,bob\n");
        EngineConfig config = new EngineConfig();
        InputConfig input = new InputConfig();
        input.setPath(csv.toString());
        input.setQueueCapacity(100);
        config.setInput(input);
        config.setOrchestrator(new com.zeotap.fanout.config.OrchestratorConfig());
        config.getOrchestrator().setVirtualThreads(true);
        config.setRetry(new com.zeotap.fanout.config.RetryConfig());
        config.setDlq(new com.zeotap.fanout.config.DlqConfig());
        SinkConfig sinkConfig = new SinkConfig();
        sinkConfig.setEnabled(true);
        sinkConfig.setRateLimitPerSecond(1000);
        sinkConfig.setSimulatedLatencyMs(0);
        config.setSinks(Map.of(
                "restApi", sinkConfig,
                "messageQueue", sinkConfig));
        AtomicReference<EngineState> stateRef = new AtomicReference<>(EngineState.RUNNING);
        Orchestrator orchestrator = new Orchestrator(config, stateRef);
        Thread runThread = new Thread(orchestrator::run);
        runThread.start();
        runThread.join(10_000);
        orchestrator.stop();
        assertTrue(orchestrator.getGlobalMetrics().getTotalRead() >= 2,
                "Expected at least 2 records processed");
        long totalSuccess = orchestrator.getSinks().stream()
                .mapToLong(s -> s.getMetrics().getSuccess())
                .sum();
        assertTrue(totalSuccess >= 2);
    }
}
