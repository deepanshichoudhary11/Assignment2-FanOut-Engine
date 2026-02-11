package com.zeotap.fanout.sink;

import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * In-memory DLQ for permanently failed records. Production would persist to a store.
 */
public final class DeadLetterQueue {

    private final BlockingQueue<String> queue;
    private final int maxSize;
    private final AtomicInteger dropped = new AtomicInteger(0);

    public DeadLetterQueue(int maxSize) {
        this.maxSize = maxSize;
        this.queue = new LinkedBlockingQueue<>(maxSize);
    }

    public boolean offer(String rawLine) {
        if (queue.offer(rawLine)) return true;
        dropped.incrementAndGet();
        return false;
    }

    public int size() {
        return queue.size();
    }

    public int getDroppedCount() {
        return dropped.get();
    }
}
