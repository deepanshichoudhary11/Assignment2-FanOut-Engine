package com.zeotap.fanout.ingestion;

import com.zeotap.fanout.domain.Record;

import java.util.Iterator;
import java.util.NoSuchElementException;
import java.util.Spliterator;
import java.util.Spliterators;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;

/**
 * Abstraction over streaming record source: one record at a time, no full load into memory.
 */
public interface RecordStream extends AutoCloseable {

    /** Next record or null if end of stream. */
    Record next();

    /** Stream of records for integration with orchestrator (bounded consumption). */
    default Stream<Record> stream() {
        Iterator<Record> it = new Iterator<>() {
            private Record nextRecord;

            @Override
            public boolean hasNext() {
                if (nextRecord != null) return true;
                nextRecord = RecordStream.this.next();
                return nextRecord != null;
            }

            @Override
            public Record next() {
                if (!hasNext()) throw new NoSuchElementException();
                Record r = nextRecord;
                nextRecord = null;
                return r;
            }
        };
        return StreamSupport.stream(
                Spliterators.spliteratorUnknownSize(it, Spliterator.ORDERED | Spliterator.NONNULL),
                false);
    }
}
