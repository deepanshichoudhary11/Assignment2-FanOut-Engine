package com.zeotap.fanout.ingestion;

import com.zeotap.fanout.config.InputConfig;
import com.zeotap.fanout.domain.Record;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Produces records from file into a bounded queue. Backpressure: put() blocks when queue is full.
 */
public final class IngestionService implements Runnable {

    private final Path inputPath;
    private final BlockingQueue<Record> queue;
    private final AtomicBoolean running = new AtomicBoolean(true);

    public IngestionService(InputConfig inputConfig, BlockingQueue<Record> queue) {
        this.inputPath = Paths.get(inputConfig.getPath());
        this.queue = queue;
    }

    @Override
    public void run() {
        boolean isCsv = inputPath.toString().toLowerCase().endsWith(".csv");
        try (RecordStream stream = openStream(isCsv)) {
            Record r;
            while (running.get() && (r = stream.next()) != null) {
                queue.put(r);
            }
        } catch (IOException e) {
            throw new RuntimeException("Ingestion failed: " + inputPath, e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Ingestion interrupted", e);
        } catch (Exception e) {
            throw new RuntimeException("Ingestion close failed", e);
        }
    }

    public void stop() {
        running.set(false);
    }

    private RecordStream openStream(boolean isCsv) throws IOException {
        if (isCsv) {
            return new StreamingRecordReader(inputPath, true);
        }
        return new StreamingRecordReader(inputPath, false);
    }
}
