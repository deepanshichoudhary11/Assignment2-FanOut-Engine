package com.zeotap.fanout.transformer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zeotap.fanout.domain.Record;

/**
 * JSONL line -> JsonNode; CSV line -> parse as key-value JSON.
 */
public final class JsonTransformer implements Transformer {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Override
    public Object transform(Record record) {
        String line = record.getRawLine().trim();
        try {
            return MAPPER.readTree(line);
        } catch (Exception e) {
            return MAPPER.createObjectNode().put("raw", line).put("error", e.getMessage());
        }
    }
}
