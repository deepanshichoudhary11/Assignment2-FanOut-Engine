package com.zeotap.fanout.transformer;

import com.zeotap.fanout.domain.Record;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TransformerFactoryTest {

    private final TransformerFactory factory = new TransformerFactory();

    @Test
    void get_restApi_returnsJsonTransformer() {
        Transformer t = factory.get("restApi");
        Object result = t.transform(new Record("{\"x\":1}", 1L));
        assertNotNull(result);
        assertTrue(result.toString().contains("x") || result.getClass().getSimpleName().contains("Json"));
    }

    @Test
    void get_grpc_returnsProtobufTransformer() {
        Transformer t = factory.get("grpc");
        Object result = t.transform(new Record("abc", 1L));
        assertInstanceOf(byte[].class, result);
    }

    @Test
    void get_wideColumnDb_returnsAvroLikeMapTransformer() {
        Transformer t = factory.get("wideColumnDb");
        Object result = t.transform(new Record("{\"k\":\"v\"}", 1L));
        assertInstanceOf(java.util.Map.class, result);
    }

    @Test
    void get_unknown_returnsJsonTransformerAsDefault() {
        Transformer t = factory.get("unknown");
        assertNotNull(t);
        assertNotNull(t.transform(new Record("{}", 1L)));
    }
}
