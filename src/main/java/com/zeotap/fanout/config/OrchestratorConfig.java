package com.zeotap.fanout.config;

public final class OrchestratorConfig {
    private boolean virtualThreads = true;
    private int maxConcurrentSinks = 4;

    public boolean isVirtualThreads() {
        return virtualThreads;
    }

    public void setVirtualThreads(boolean virtualThreads) {
        this.virtualThreads = virtualThreads;
    }

    public int getMaxConcurrentSinks() {
        return maxConcurrentSinks;
    }

    public void setMaxConcurrentSinks(int maxConcurrentSinks) {
        this.maxConcurrentSinks = maxConcurrentSinks;
    }
}
