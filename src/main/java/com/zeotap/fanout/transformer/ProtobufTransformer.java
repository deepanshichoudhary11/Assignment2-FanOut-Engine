package com.zeotap.fanout.transformer;

import com.zeotap.fanout.domain.Record;

import java.nio.charset.StandardCharsets;

/**
 * Mock: no real protobuf dependency. Produces bytes (UTF-8 of line) as placeholder.
 */
public final class ProtobufTransformer implements Transformer {

    @Override
    public Object transform(Record record) {
        return record.getRawLine().getBytes(StandardCharsets.UTF_8);
    }
}
