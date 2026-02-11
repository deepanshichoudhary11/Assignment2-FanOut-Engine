package com.zeotap.fanout.orchestrator;

/**
 * Engine lifecycle state. Used for graceful shutdown and metrics reporting.
 */
public enum EngineState {
    RUNNING,
    COMPLETED,
    SHUTTING_DOWN
}
