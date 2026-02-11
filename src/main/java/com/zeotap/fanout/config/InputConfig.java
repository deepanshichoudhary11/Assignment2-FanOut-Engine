package com.zeotap.fanout.config;

public final class InputConfig {
    private String path = "data/sample.csv";
    private int queueCapacity = 10_000;

    public String getPath() {
        return path;
    }

    public void setPath(String path) {
        this.path = path;
    }

    public int getQueueCapacity() {
        return queueCapacity;
    }

    public void setQueueCapacity(int queueCapacity) {
        this.queueCapacity = queueCapacity;
    }
}
