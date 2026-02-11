package com.zeotap.fanout.config;

import org.yaml.snakeyaml.Yaml;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Loads application.yaml from classpath or file path.
 * Production would typically use a config server or env overrides.
 */
public final class ConfigLoader {

    private static final String DEFAULT_CONFIG = "application.yaml";

    public static EngineConfig load() {
        return loadFromClasspath(DEFAULT_CONFIG);
    }

    @SuppressWarnings("unchecked")
    public static EngineConfig loadFromClasspath(String resource) {
        try (InputStream in = ConfigLoader.class.getClassLoader().getResourceAsStream(resource)) {
            if (in == null) {
                throw new IllegalStateException("Config resource not found: " + resource);
            }
            Yaml yaml = new Yaml();
            Map<String, Object> raw = yaml.load(in);
            if (raw == null) {
                throw new IllegalStateException("Empty config: " + resource);
            }
            return mapToEngineConfig(raw);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to load config: " + resource, e);
        }
    }

    public static EngineConfig loadFromPath(String path) {
        Path p = Paths.get(path);
        if (!Files.exists(p)) {
            throw new IllegalStateException("Config file not found: " + path);
        }
        try (InputStream in = Files.newInputStream(p)) {
            Yaml yaml = new Yaml();
            Map<String, Object> raw = yaml.load(in);
            return mapToEngineConfig(raw != null ? raw : Map.of());
        } catch (Exception e) {
            throw new IllegalStateException("Failed to load config from " + path, e);
        }
    }

    @SuppressWarnings("unchecked")
    private static EngineConfig mapToEngineConfig(Map<String, Object> raw) {
        EngineConfig config = new EngineConfig();

        if (raw.get("input") instanceof Map) {
            config.setInput(mapToInputConfig((Map<String, Object>) raw.get("input")));
        } else {
            config.setInput(new InputConfig());
        }
        if (raw.get("orchestrator") instanceof Map) {
            config.setOrchestrator(mapToOrchestratorConfig((Map<String, Object>) raw.get("orchestrator")));
        } else {
            config.setOrchestrator(new OrchestratorConfig());
        }
        if (raw.get("metrics") instanceof Map) {
            config.setMetrics(mapToMetricsConfig((Map<String, Object>) raw.get("metrics")));
        } else {
            config.setMetrics(new MetricsConfig());
        }
        if (raw.get("retry") instanceof Map) {
            config.setRetry(mapToRetryConfig((Map<String, Object>) raw.get("retry")));
        } else {
            config.setRetry(new RetryConfig());
        }
        if (raw.get("sinks") instanceof Map) {
            config.setSinks(mapToSinksConfig((Map<String, Object>) raw.get("sinks")));
        }
        if (raw.get("dlq") instanceof Map) {
            config.setDlq(mapToDlqConfig((Map<String, Object>) raw.get("dlq")));
        } else {
            config.setDlq(new DlqConfig());
        }
        return config;
    }

    private static InputConfig mapToInputConfig(Map<String, Object> m) {
        InputConfig c = new InputConfig();
        if (m.get("path") != null) c.setPath(String.valueOf(m.get("path")));
        if (m.get("queueCapacity") != null) c.setQueueCapacity(number(m.get("queueCapacity"), 10_000));
        return c;
    }

    private static OrchestratorConfig mapToOrchestratorConfig(Map<String, Object> m) {
        OrchestratorConfig c = new OrchestratorConfig();
        if (m.get("virtualThreads") != null) c.setVirtualThreads(Boolean.TRUE.equals(m.get("virtualThreads")));
        if (m.get("maxConcurrentSinks") != null) c.setMaxConcurrentSinks(number(m.get("maxConcurrentSinks"), 4));
        return c;
    }

    private static MetricsConfig mapToMetricsConfig(Map<String, Object> m) {
        MetricsConfig c = new MetricsConfig();
        if (m.get("reportIntervalSeconds") != null) c.setReportIntervalSeconds(number(m.get("reportIntervalSeconds"), 5));
        return c;
    }

    private static RetryConfig mapToRetryConfig(Map<String, Object> m) {
        RetryConfig c = new RetryConfig();
        if (m.get("maxAttempts") != null) c.setMaxAttempts(number(m.get("maxAttempts"), 3));
        if (m.get("initialBackoffMs") != null) c.setInitialBackoffMs(number(m.get("initialBackoffMs"), 100));
        if (m.get("maxBackoffMs") != null) c.setMaxBackoffMs(number(m.get("maxBackoffMs"), 5000));
        if (m.get("backoffMultiplier") != null) c.setBackoffMultiplier(doubleVal(m.get("backoffMultiplier"), 2.0));
        return c;
    }

    private static Map<String, SinkConfig> mapToSinksConfig(Map<String, Object> m) {
        Map<String, SinkConfig> out = new LinkedHashMap<>();
        for (Map.Entry<String, Object> e : m.entrySet()) {
            if (e.getValue() instanceof Map) {
                out.put(e.getKey(), mapToSinkConfig((Map<String, Object>) e.getValue()));
            }
        }
        return out;
    }

    private static SinkConfig mapToSinkConfig(Map<String, Object> m) {
        SinkConfig c = new SinkConfig();
        if (m.get("enabled") != null) c.setEnabled(Boolean.TRUE.equals(m.get("enabled")));
        if (m.get("rateLimitPerSecond") != null) c.setRateLimitPerSecond(doubleVal(m.get("rateLimitPerSecond"), 500));
        if (m.get("simulatedLatencyMs") != null) c.setSimulatedLatencyMs(number(m.get("simulatedLatencyMs"), 1));
        return c;
    }

    private static DlqConfig mapToDlqConfig(Map<String, Object> m) {
        DlqConfig c = new DlqConfig();
        if (m.get("enabled") != null) c.setEnabled(Boolean.TRUE.equals(m.get("enabled")));
        if (m.get("maxSize") != null) c.setMaxSize(number(m.get("maxSize"), 100_000));
        return c;
    }

    private static int number(Object o, int def) {
        if (o == null) return def;
        if (o instanceof Number) return ((Number) o).intValue();
        try {
            return Integer.parseInt(String.valueOf(o));
        } catch (NumberFormatException e) {
            return def;
        }
    }

    private static double doubleVal(Object o, double def) {
        if (o == null) return def;
        if (o instanceof Number) return ((Number) o).doubleValue();
        try {
            return Double.parseDouble(String.valueOf(o));
        } catch (NumberFormatException e) {
            return def;
        }
    }
}
