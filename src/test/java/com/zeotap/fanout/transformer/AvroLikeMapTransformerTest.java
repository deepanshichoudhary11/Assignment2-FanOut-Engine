package com.zeotap.fanout.transformer;

import com.zeotap.fanout.domain.Record;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class AvroLikeMapTransformerTest {

    private final AvroLikeMapTransformer transformer = new AvroLikeMapTransformer();

    @Test
    void transform_jsonObject_returnsMap() {
        Record record = new Record("{\"a\":1,\"b\":\"x\"}", 1L);
        Object result = transformer.transform(record);
        assertInstanceOf(Map.class, result);
        @SuppressWarnings("unchecked")
        Map<String, Object> map = (Map<String, Object>) result;
        assertEquals(1, map.get("a"));
        assertEquals("x", map.get("b"));
    }

    @Test
    void transform_invalidJson_returnsFallbackWithRawAndSeq() {
        Record record = new Record("plain text", 42L);
        Object result = transformer.transform(record);
        assertInstanceOf(Map.class, result);
        @SuppressWarnings("unchecked")
        Map<String, Object> map = (Map<String, Object>) result;
        assertEquals("plain text", map.get("raw"));
        assertEquals(42L, map.get("_seq"));
    }
}
