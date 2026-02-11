package com.zeotap.fanout.config;

public final class MetricsConfig {
    private int reportIntervalSeconds = 5;

    public int getReportIntervalSeconds() {
        return reportIntervalSeconds;
    }

    public void setReportIntervalSeconds(int reportIntervalSeconds) {
        this.reportIntervalSeconds = reportIntervalSeconds;
    }
}
