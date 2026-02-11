package com.zeotap.fanout.transformer;

import com.fasterxml.jackson.databind.JsonNode;
import com.zeotap.fanout.domain.Record;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JsonTransformerTest {

    private final JsonTransformer transformer = new JsonTransformer();

    @Test
    void transform_jsonl_returnsJsonNode() {
        Record record = new Record("{\"id\":1,\"name\":\"test\"}", 1L);
        Object result = transformer.transform(record);
        assertInstanceOf(JsonNode.class, result);
        JsonNode node = (JsonNode) result;
        assertEquals(1, node.get("id").asInt());
        assertEquals("test", node.get("name").asText());
    }

    @Test
    void transform_invalidJson_returnsFallbackWithError() {
        Record record = new Record("not json", 2L);
        Object result = transformer.transform(record);
        assertInstanceOf(JsonNode.class, result);
        JsonNode node = (JsonNode) result;
        assertTrue(node.has("raw"));
        assertTrue(node.has("error"));
    }
}
