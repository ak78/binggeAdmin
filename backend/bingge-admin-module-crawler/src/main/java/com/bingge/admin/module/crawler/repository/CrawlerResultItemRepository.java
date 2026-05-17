package com.bingge.admin.module.crawler.repository;

import com.bingge.admin.module.crawler.util.JsonbUtils;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 爬虫结构化结果行数据访问。
 * <p>AI-GENERATED (Cursor)</p>
 */
@Repository
public class CrawlerResultItemRepository {

    private final NamedParameterJdbcTemplate jdbc;

    public CrawlerResultItemRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Map<String, Object>> findRowsByResultId(long resultId) {
        String sql = """
                SELECT row_index, row_data::text AS row_data
                FROM crawler.crawler_result_item
                WHERE result_id = :resultId
                ORDER BY row_index
                """;
        return jdbc.query(sql, new MapSqlParameterSource("resultId", resultId), this::mapRow);
    }

    private Map<String, Object> mapRow(ResultSet rs, int rowNum) throws SQLException {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("_rowIndex", rs.getInt("row_index"));
        JsonNode data = JsonbUtils.parseJsonNode(rs.getString("row_data"));
        if (data.isObject()) {
            data.fields().forEachRemaining(e -> row.put(e.getKey(), jsonToValue(e.getValue())));
        } else {
            row.put("value", data.asText());
        }
        return row;
    }

    private Object jsonToValue(JsonNode node) {
        if (node == null || node.isNull()) {
            return null;
        }
        if (node.isTextual()) {
            return node.asText();
        }
        if (node.isNumber()) {
            return node.numberValue();
        }
        if (node.isBoolean()) {
            return node.asBoolean();
        }
        return node.toString();
    }
}
