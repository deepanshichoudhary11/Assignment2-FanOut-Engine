package com.zeotap.fanout.orchestrator;

import com.zeotap.fanout.config.EngineConfig;
import com.zeotap.fanout.domain.Record;
import com.zeotap.fanout.ingestion.IngestionService;
import com.zeotap.fanout.metrics.GlobalMetrics;
import com.zeotap.fanout.sink.Sink;
import com.zeotap.fanout.sink.SinkRegistry;
import com.zeotap.fanout.transformer.Transformer;
import com.zeotap.fanout.transformer.TransformerFactory;

import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Coordinates ingestion and sink dispatch. Virtual threads for parallelism; bounded queue for backpressure.
 * Producer (ingestion) blocks only when queue is full; consumer never blocks producer on sink completion.
 * Sets state to COMPLETED when producer and queue are drained so metrics reporter can print final snapshot and exit.
 */
public final class Orchestrator {

    private final EngineConfig config;
    private final BlockingQueue<Record> queue;
    private final List<Sink> sinks;
    private final TransformerFactory transformerFactory;
    private final GlobalMetrics globalMetrics;
    private final AtomicBoolean running = new AtomicBoolean(true);
    private final AtomicReference<EngineState> stateRef;

    public Orchestrator(EngineConfig config, AtomicReference<EngineState> stateRef) {
        this.config = config;
        this.stateRef = stateRef;
        int capacity = config.getInput() != null ? config.getInput().getQueueCapacity() : 10_000;
        this.queue = new LinkedBlockingQueue<>(capacity);
        this.sinks = SinkRegistry.createSinks(config);
        this.transformerFactory = new TransformerFactory();
        this.globalMetrics = new GlobalMetrics();
    }

    public void run() {
        var executor = config.getOrchestrator() != null && config.getOrchestrator().isVirtualThreads()
                ? java.util.concurrent.Executors.newVirtualThreadPerTaskExecutor()
                : java.util.concurrent.Executors.newCachedThreadPool();

        Thread producer = new Thread(new IngestionService(config.getInput(), queue), "ingestion");
        producer.start();

        try {
            while (running.get()) {
                Record record;
                try {
                    record = queue.poll(1, TimeUnit.SECONDS);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
                if (record == null) {
                    if (!producer.isAlive() && queue.isEmpty()) break;
                    continue;
                }
                globalMetrics.incrementAndGetRead();
                dispatchToSinks(record, executor);
            }
        } finally {
            running.set(false);
            stateRef.set(EngineState.COMPLETED);
            try {
                producer.join(5_000);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
    }

    public void stop() {
        running.set(false);
        stateRef.set(EngineState.SHUTTING_DOWN);
    }

    public GlobalMetrics getGlobalMetrics() {
        return globalMetrics;
    }

    public List<Sink> getSinks() {
        return sinks;
    }

    private void dispatchToSinks(Record record, java.util.concurrent.Executor executor) {
        List<CompletableFuture<Void>> futures = sinks.stream()
                .map(sink -> CompletableFuture.runAsync(() -> {
                    Transformer transformer = transformerFactory.get(sink.name());
                    Object payload = transformer.transform(record);
                    sink.send(payload, record.getRawLine());
                }, executor))
                .toList();
        CompletableFuture.allOf(futures.toArray(CompletableFuture[]::new)).join();
    }
}
