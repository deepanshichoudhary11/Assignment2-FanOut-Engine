package com.zeotap.fanout.config;

import java.util.Map;

/**
 * Root configuration loaded from application.yaml.
 * Immutable after load; no runtime mutation.
 */
public final class EngineConfig {

    private InputConfig input;
    private OrchestratorConfig orchestrator;
    private MetricsConfig metrics;
    private RetryConfig retry;
    private Map<String, SinkConfig> sinks;
    private DlqConfig dlq;

    public InputConfig getInput() {
        return input;
    }

    public void setInput(InputConfig input) {
        this.input = input;
    }

    public OrchestratorConfig getOrchestrator() {
        return orchestrator;
    }

    public void setOrchestrator(OrchestratorConfig orchestrator) {
        this.orchestrator = orchestrator;
    }

    public MetricsConfig getMetrics() {
        return metrics;
    }

    public void setMetrics(MetricsConfig metrics) {
        this.metrics = metrics;
    }

    public RetryConfig getRetry() {
        return retry;
    }

    public void setRetry(RetryConfig retry) {
        this.retry = retry;
    }

    public Map<String, SinkConfig> getSinks() {
        return sinks;
    }

    public void setSinks(Map<String, SinkConfig> sinks) {
        this.sinks = sinks;
    }

    public DlqConfig getDlq() {
        return dlq;
    }

    public void setDlq(DlqConfig dlq) {
        this.dlq = dlq;
    }
}
