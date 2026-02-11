package com.zeotap.fanout.transformer;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Select transformer by sink type. Extensible: register new sink type -> transformer without changing orchestrator.
 */
public final class TransformerFactory {

    private static final Map<String, Transformer> REGISTRY = new ConcurrentHashMap<>();

    static {
        REGISTRY.put("restapi", new JsonTransformer());
        REGISTRY.put("grpc", new ProtobufTransformer());
        REGISTRY.put("messagequeue", new XmlTransformer());
        REGISTRY.put("widecolumndb", new AvroLikeMapTransformer());
    }

    public Transformer get(String sinkType) {
        Transformer t = REGISTRY.get(sinkType != null ? sinkType.toLowerCase() : "");
        return t != null ? t : new JsonTransformer();
    }

    public static void register(String sinkType, Transformer transformer) {
        REGISTRY.put(sinkType.toLowerCase(), transformer);
    }
}
