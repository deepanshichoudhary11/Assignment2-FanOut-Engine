package com.zeotap.fanout.transformer;

import com.zeotap.fanout.domain.Record;

/**
 * Strategy: convert a record into the format required by a sink.
 */
public interface Transformer {

    /**
     * Transform raw record into payload for this sink type.
     * @return payload (e.g. byte[], Map, String) for Sink.send()
     */
    Object transform(Record record);
}
