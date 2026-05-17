package com.bingge.admin.module.crawler.util;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.postgresql.util.PGobject;

import java.sql.SQLException;
import java.util.Map;

/**
 * PostgreSQL JSONB 与 Jackson 转换工具。
 * <p>AI-GENERATED (Cursor)</p>
 */
public final class JsonbUtils {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private JsonbUtils() {
    }

    public static PGobject toJsonb(Object value) throws SQLException {
        try {
            PGobject pg = new PGobject();
            pg.setType("jsonb");
            pg.setValue(MAPPER.writeValueAsString(value == null ? Map.of() : value));
            return pg;
        } catch (JsonProcessingException e) {
            throw new SQLException("JSON serialize failed", e);
        }
    }

    public static JsonNode parseJsonNode(String json) {
        if (json == null || json.isBlank()) {
            return MAPPER.createObjectNode();
        }
        try {
            return MAPPER.readTree(json);
        } catch (JsonProcessingException e) {
            return MAPPER.createObjectNode();
        }
    }

    public static Map<String, Object> parseMap(String json) {
        if (json == null || json.isBlank()) {
            return Map.of();
        }
        try {
            return MAPPER.readValue(json, new TypeReference<>() {
            });
        } catch (JsonProcessingException e) {
            return Map.of();
        }
    }
}
