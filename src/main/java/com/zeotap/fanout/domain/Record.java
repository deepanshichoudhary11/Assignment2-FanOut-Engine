package com.zeotap.fanout.domain;

/**
 * Single record flowing through the pipeline. Immutable; holds the raw line for transformation.
 */
public final class Record {
    private final String rawLine;
    private final long sequenceNumber;

    public Record(String rawLine, long sequenceNumber) {
        this.rawLine = rawLine;
        this.sequenceNumber = sequenceNumber;
    }

    public String getRawLine() {
        return rawLine;
    }

    public long getSequenceNumber() {
        return sequenceNumber;
    }
}
