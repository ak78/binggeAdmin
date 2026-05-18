package com.bingge.admin.module.crawler.repository;

import com.bingge.admin.module.crawler.domain.TaskStatus;
import com.bingge.admin.module.crawler.dto.CrawlerTaskDetailVO;
import com.bingge.admin.module.crawler.dto.CrawlerTaskQuery;
import com.bingge.admin.module.crawler.dto.CrawlerTaskVO;
import com.bingge.admin.module.crawler.util.JsonbUtils;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * 爬虫任务数据访问。
 * <p>AI-GENERATED (Cursor)</p>
 */
@Repository
public class CrawlerTaskRepository {

    private static final String LATERAL_JOIN = """
            LEFT JOIN LATERAL (
                SELECT id, status, progress_pct, started_at
                FROM crawler.crawler_job_result
                WHERE task_id = t.id
                ORDER BY started_at DESC NULLS LAST, created_at DESC
                LIMIT 1
            ) r ON true
            """;

    private final NamedParameterJdbcTemplate jdbc;

    public CrawlerTaskRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public long insert(String name, String type, String targetUrl, String authTokenEnc, JsonNode crawlRules,
                       String cronExpr, boolean riskCheckEnabled, boolean forceBypassRobots) throws SQLException {
        String sql = """
                INSERT INTO crawler.crawler_task
                (name, type, target_url, auth_token_enc, crawl_rules, cron_expr,
                 risk_check_enabled, force_bypass_robots, task_status)
                VALUES (:name, :type, :targetUrl, :authTokenEnc, :crawlRules, :cronExpr,
                        :riskCheckEnabled, :forceBypassRobots, :taskStatus)
                """;
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("name", name)
                .addValue("type", type)
                .addValue("targetUrl", targetUrl)
                .addValue("authTokenEnc", authTokenEnc)
                .addValue("crawlRules", JsonbUtils.toJsonb(crawlRules))
                .addValue("cronExpr", cronExpr)
                .addValue("riskCheckEnabled", riskCheckEnabled)
                .addValue("forceBypassRobots", forceBypassRobots)
                .addValue("taskStatus", TaskStatus.PENDING.name());
        GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(sql, params, keyHolder, new String[]{"id"});
        Number key = keyHolder.getKey();
        return key == null ? 0L : key.longValue();
    }

    public int update(long id, String name, String type, String targetUrl, String authTokenEnc, JsonNode crawlRules,
                      String cronExpr, boolean riskCheckEnabled, boolean forceBypassRobots) throws SQLException {
        String sql = """
                UPDATE crawler.crawler_task SET
                    name = :name, type = :type, target_url = :targetUrl,
                    auth_token_enc = :authTokenEnc, crawl_rules = :crawlRules,
                    cron_expr = :cronExpr, risk_check_enabled = :riskCheckEnabled,
                    force_bypass_robots = :forceBypassRobots, updated_at = NOW()
                WHERE id = :id AND deleted = false
                """;
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("id", id)
                .addValue("name", name)
                .addValue("type", type)
                .addValue("targetUrl", targetUrl)
                .addValue("authTokenEnc", authTokenEnc)
                .addValue("crawlRules", JsonbUtils.toJsonb(crawlRules))
                .addValue("cronExpr", cronExpr)
                .addValue("riskCheckEnabled", riskCheckEnabled)
                .addValue("forceBypassRobots", forceBypassRobots);
        return jdbc.update(sql, params);
    }

    public int softDelete(long id) {
        return jdbc.update(
                "UPDATE crawler.crawler_task SET deleted = true, updated_at = NOW() WHERE id = :id AND deleted = false",
                new MapSqlParameterSource("id", id));
    }

    public int updateTaskStatus(long id, TaskStatus status) {
        return jdbc.update(
                """
                        UPDATE crawler.crawler_task
                        SET task_status = :status, updated_at = NOW()
                        WHERE id = :id AND deleted = false
                        """,
                new MapSqlParameterSource()
                        .addValue("id", id)
                        .addValue("status", status.name()));
    }

    /**
     * 查询需要注册 Cron 调度的任务 ID。
     */
    public List<Long> findSchedulableTaskIds() {
        String sql = """
                SELECT id FROM crawler.crawler_task
                WHERE deleted = false
                  AND task_status <> 'PAUSED'
                  AND cron_expr IS NOT NULL
                  AND TRIM(cron_expr) <> ''
                """;
        return jdbc.query(sql, new MapSqlParameterSource(), (rs, rowNum) -> rs.getLong("id"));
    }

    public Optional<CrawlerTaskDetailVO> findDetailById(long id) {
        String sql = """
                SELECT id, name, type, target_url, auth_token_enc, crawl_rules::text AS crawl_rules,
                       cron_expr, risk_check_enabled, force_bypass_robots, task_status,
                       created_at, updated_at
                FROM crawler.crawler_task
                WHERE id = :id AND deleted = false
                """;
        List<CrawlerTaskDetailVO> list = jdbc.query(sql, new MapSqlParameterSource("id", id), this::mapDetail);
        return list.stream().findFirst();
    }

    public List<CrawlerTaskVO> findPage(CrawlerTaskQuery query) {
        StringBuilder sql = new StringBuilder("""
                SELECT t.id, t.name, t.type, t.target_url, t.task_status, t.cron_expr,
                       r.id AS latest_result_id, r.status AS latest_result_status,
                       r.progress_pct AS latest_progress_pct, r.started_at AS latest_result_started_at,
                       t.created_at, t.updated_at
                FROM crawler.crawler_task t
                """);
        sql.append(LATERAL_JOIN);
        sql.append(" WHERE t.deleted = false ");
        MapSqlParameterSource params = buildFilterParams(query, sql);
        sql.append(" ORDER BY t.updated_at DESC LIMIT :limit OFFSET :offset ");
        params.addValue("limit", query.getSize());
        params.addValue("offset", query.offset());
        return jdbc.query(sql.toString(), params, this::mapListVo);
    }

    public long count(CrawlerTaskQuery query) {
        StringBuilder sql = new StringBuilder("""
                SELECT COUNT(*)
                FROM crawler.crawler_task t
                """);
        sql.append(LATERAL_JOIN);
        sql.append(" WHERE t.deleted = false ");
        MapSqlParameterSource params = buildFilterParams(query, sql);
        Long total = jdbc.queryForObject(sql.toString(), params, Long.class);
        return total == null ? 0L : total;
    }

    private MapSqlParameterSource buildFilterParams(CrawlerTaskQuery query, StringBuilder sql) {
        MapSqlParameterSource params = new MapSqlParameterSource();
        if (query.getType() != null && !query.getType().isBlank()) {
            sql.append(" AND t.type = :type ");
            params.addValue("type", query.getType());
        }
        if (query.getName() != null && !query.getName().isBlank()) {
            sql.append(" AND t.name ILIKE :name ");
            params.addValue("name", "%" + query.getName().trim() + "%");
        }
        if (query.getTargetUrl() != null && !query.getTargetUrl().isBlank()) {
            sql.append(" AND t.target_url ILIKE :targetUrl ");
            params.addValue("targetUrl", "%" + query.getTargetUrl().trim() + "%");
        }
        if (query.getTaskStatus() != null && !query.getTaskStatus().isBlank()) {
            sql.append(" AND t.task_status = :taskStatus ");
            params.addValue("taskStatus", query.getTaskStatus());
        }
        if (query.getLatestResultStatus() != null && !query.getLatestResultStatus().isBlank()) {
            sql.append(" AND r.status = :latestResultStatus ");
            params.addValue("latestResultStatus", query.getLatestResultStatus());
        }
        return params;
    }

    private CrawlerTaskVO mapListVo(ResultSet rs, int rowNum) throws SQLException {
        CrawlerTaskVO vo = new CrawlerTaskVO();
        vo.setId(rs.getLong("id"));
        vo.setName(rs.getString("name"));
        vo.setType(rs.getString("type"));
        vo.setTargetUrl(rs.getString("target_url"));
        vo.setTaskStatus(rs.getString("task_status"));
        vo.setCronExpr(rs.getString("cron_expr"));
        long latestId = rs.getLong("latest_result_id");
        if (!rs.wasNull()) {
            vo.setLatestResultId(latestId);
        }
        vo.setLatestResultStatus(rs.getString("latest_result_status"));
        int progress = rs.getInt("latest_progress_pct");
        if (!rs.wasNull()) {
            vo.setLatestProgressPct(progress);
        }
        vo.setLatestResultStartedAt(toInstant(rs.getTimestamp("latest_result_started_at")));
        vo.setCreatedAt(toInstant(rs.getTimestamp("created_at")));
        vo.setUpdatedAt(toInstant(rs.getTimestamp("updated_at")));
        return vo;
    }

    private CrawlerTaskDetailVO mapDetail(ResultSet rs, int rowNum) throws SQLException {
        CrawlerTaskDetailVO vo = new CrawlerTaskDetailVO();
        vo.setId(rs.getLong("id"));
        vo.setName(rs.getString("name"));
        vo.setType(rs.getString("type"));
        vo.setTargetUrl(rs.getString("target_url"));
        vo.setAuthToken(rs.getString("auth_token_enc"));
        vo.setCrawlRules(JsonbUtils.parseJsonNode(rs.getString("crawl_rules")));
        vo.setCronExpr(rs.getString("cron_expr"));
        vo.setRiskCheckEnabled(rs.getBoolean("risk_check_enabled"));
        vo.setForceBypassRobots(rs.getBoolean("force_bypass_robots"));
        vo.setTaskStatus(rs.getString("task_status"));
        vo.setCreatedAt(toInstant(rs.getTimestamp("created_at")));
        vo.setUpdatedAt(toInstant(rs.getTimestamp("updated_at")));
        return vo;
    }

    /**
     * 查询历史任务中已使用的类型（去重、非空）。
     */
    public List<String> findDistinctTypes() {
        String sql = """
                SELECT DISTINCT type FROM crawler.crawler_task
                WHERE deleted = false AND type IS NOT NULL AND TRIM(type) <> ''
                ORDER BY type
                """;
        return jdbc.queryForList(sql, Map.of(), String.class);
    }

    private Instant toInstant(Timestamp ts) {
        return ts == null ? null : ts.toInstant();
    }
}
