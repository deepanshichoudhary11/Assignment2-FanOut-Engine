package com.zeotap.fanout.transformer;

import com.zeotap.fanout.domain.Record;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class ProtobufTransformerTest {

    private final ProtobufTransformer transformer = new ProtobufTransformer();

    @Test
    void transform_returnsUtf8Bytes() {
        Record record = new Record("hello", 1L);
        Object result = transformer.transform(record);
        assertInstanceOf(byte[].class, result);
        byte[] bytes = (byte[]) result;
        assertEquals("hello", new String(bytes, StandardCharsets.UTF_8));
    }
}
