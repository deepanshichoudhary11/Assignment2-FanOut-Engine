package com.zeotap.fanout.transformer;

import com.fasterxml.jackson.dataformat.xml.XmlMapper;
import com.zeotap.fanout.domain.Record;

import java.util.Map;

/**
 * Wraps line in a simple XML element; if line looks like XML, parse to Map.
 */
public final class XmlTransformer implements Transformer {

    private static final XmlMapper XML_MAPPER = new XmlMapper();

    @Override
    public Object transform(Record record) {
        String line = record.getRawLine().trim();
        if (line.startsWith("<")) {
            try {
                return XML_MAPPER.readValue(line, Map.class);
            } catch (Exception ignored) {
                // fallback to wrapper
            }
        }
        return "<record><value>" + escape(line) + "</value></record>";
    }

    private static String escape(String s) {
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
