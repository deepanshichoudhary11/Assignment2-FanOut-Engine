package com.zeotap.fanout.transformer;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.zeotap.fanout.domain.Record;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Produces Map&lt;String, Object&gt; for wide-column / Avro-like sinks.
 */
public final class AvroLikeMapTransformer implements Transformer {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Override
    public Object transform(Record record) {
        String line = record.getRawLine().trim();
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> parsed = MAPPER.readValue(line, Map.class);
            return new LinkedHashMap<>(parsed);
        } catch (Exception e) {
            Map<String, Object> fallback = new LinkedHashMap<>();
            fallback.put("raw", line);
            fallback.put("_seq", record.getSequenceNumber());
            return fallback;
        }
    }
}
