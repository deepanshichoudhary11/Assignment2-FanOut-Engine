package com.zeotap.fanout.sink;

import com.zeotap.fanout.config.DlqConfig;
import com.zeotap.fanout.config.EngineConfig;
import com.zeotap.fanout.config.SinkConfig;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Builds enabled sinks from config. Adding a new sink = add implementation + config entry; orchestrator unchanged.
 */
public final class SinkRegistry {

    public static List<Sink> createSinks(EngineConfig config) {
        DeadLetterQueue dlq = null;
        if (config.getDlq() != null && config.getDlq().isEnabled()) {
            dlq = new DeadLetterQueue(config.getDlq().getMaxSize());
        }
        var retry = config.getRetry() != null ? config.getRetry() : new com.zeotap.fanout.config.RetryConfig();
        List<Sink> sinks = new ArrayList<>();
        Map<String, SinkConfig> sinkConfigs = config.getSinks();
        if (sinkConfigs == null) return sinks;

        for (Map.Entry<String, SinkConfig> e : sinkConfigs.entrySet()) {
            if (!e.getValue().isEnabled()) continue;
            Sink sink = createSink(e.getKey(), e.getValue(), retry, dlq);
            if (sink != null) sinks.add(sink);
        }
        return sinks;
    }

    private static Sink createSink(String name, SinkConfig cfg, com.zeotap.fanout.config.RetryConfig retry, DeadLetterQueue dlq) {
        return switch (name) {
            case "restApi" -> new RestApiSink(cfg, retry, dlq);
            case "grpc" -> new GrpcSink(cfg, retry, dlq);
            case "messageQueue" -> new MessageQueueSink(cfg, retry, dlq);
            case "wideColumnDb" -> new WideColumnDbSink(cfg, retry, dlq);
            default -> null;
        };
    }
}
