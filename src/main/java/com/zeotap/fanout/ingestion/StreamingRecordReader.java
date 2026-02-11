package com.zeotap.fanout.ingestion;

import com.zeotap.fanout.domain.Record;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Streaming reader: CSV or JSONL. Emits one record per line; supports 100GB+ with constant memory.
 */
public final class StreamingRecordReader implements RecordStream {

    private final BufferedReader reader;
    private final AtomicLong sequence = new AtomicLong(0);
    private final boolean skipHeader;
    private boolean headerSkipped;

    public StreamingRecordReader(Path path, boolean skipHeader) throws IOException {
        this.reader = Files.newBufferedReader(path, StandardCharsets.UTF_8);
        this.skipHeader = skipHeader;
        this.headerSkipped = !skipHeader;
    }

    @Override
    public Record next() {
        try {
            String line = reader.readLine();
            if (line == null) return null;
            if (skipHeader && !headerSkipped) {
                headerSkipped = true;
                return next();
            }
            if (line.isBlank()) return next();
            return new Record(line, sequence.incrementAndGet());
        } catch (IOException e) {
            throw new RuntimeException("Read failed", e);
        }
    }

    @Override
    public void close() throws IOException {
        reader.close();
    }
}
