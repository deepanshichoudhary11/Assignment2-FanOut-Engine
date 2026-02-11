package com.zeotap.fanout.sink;

import com.zeotap.fanout.metrics.SinkMetrics;

/**
 * Strategy + Observer: each sink sends records and exposes metrics.
 * Extensible: new sink implementation does not require orchestrator changes.
 */
public interface Sink {

    /** Sink identifier (e.g. "restApi", "grpc"). */
    String name();

    /**
     * Send one transformed payload. Implementations apply rate limit, retry, and record success/failure.
     * @param payload transformed record (bytes, Map, JsonNode, etc.)
     * @param rawLine original line for DLQ on permanent failure
     */
    void send(Object payload, String rawLine);

    SinkMetrics getMetrics();
}
