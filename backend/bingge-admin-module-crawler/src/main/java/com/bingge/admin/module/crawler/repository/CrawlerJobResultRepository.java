package com.bingge.admin.module.crawler.repository;

import com.bingge.admin.module.crawler.domain.ResultStatus;
import com.bingge.admin.module.crawler.dto.CrawlerResultQuery;
import com.bingge.admin.module.crawler.dto.CrawlerResultVO;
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
import java.util.Optional;

/**
 * 爬虫执行结果数据访问。
 * <p>AI-GENERATED (Cursor)</p>
 */
@Repository
public class CrawlerJobResultRepository {

    private final NamedParameterJdbcTemplate jdbc;

    public CrawlerJobResultRepository(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public Optional<CrawlerResultVO> findById(long id) {
        String sql = baseSelectSql() + " WHERE r.id = :id AND t.deleted = false ";
        List<CrawlerResultVO> list = jdbc.query(sql, new MapSqlParameterSource("id", id), this::mapVo);
        return list.stream().findFirst();
    }

    public List<CrawlerResultVO> findPage(CrawlerResultQuery query) {
        StringBuilder sql = new StringBuilder(baseSelectSql());
        sql.append(" WHERE t.deleted = false ");
        MapSqlParameterSource params = buildFilter(query, sql);
        sql.append(" ORDER BY r.started_at DESC NULLS LAST, r.created_at DESC ");
        sql.append(" LIMIT :limit OFFSET :offset ");
        params.addValue("limit", query.getSize());
        params.addValue("offset", query.offset());
        return jdbc.query(sql.toString(), params, this::mapVo);
    }

    public List<CrawlerResultVO> findByTaskId(long taskId, int limit, int offset) {
        String sql = baseSelectSql() + """
                 WHERE r.task_id = :taskId AND t.deleted = false
                 ORDER BY r.started_at DESC NULLS LAST, r.created_at DESC
                 LIMIT :limit OFFSET :offset
                """;
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("taskId", taskId)
                .addValue("limit", limit)
                .addValue("offset", offset);
        return jdbc.query(sql, params, this::mapVo);
    }

    public long countByTaskId(long taskId) {
        String sql = """
                SELECT COUNT(*) FROM crawler.crawler_job_result r
                JOIN crawler.crawler_task t ON t.id = r.task_id
                WHERE r.task_id = :taskId AND t.deleted = false
                """;
        Long total = jdbc.queryForObject(sql, new MapSqlParameterSource("taskId", taskId), Long.class);
        return total == null ? 0L : total;
    }

    public long insertQueued(long taskId) {
        String sql = """
                INSERT INTO crawler.crawler_job_result (task_id, status, progress_pct, started_at)
                VALUES (:taskId, :status, 0, NOW())
                """;
        MapSqlParameterSource params = new MapSqlParameterSource()
                .addValue("taskId", taskId)
                .addValue("status", ResultStatus.QUEUED.name());
        GeneratedKeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(sql, params, keyHolder, new String[]{"id"});
        Number key = keyHolder.getKey();
        return key == null ? 0L : key.longValue();
    }

    public int markRunning(long resultId) {
        return jdbc.update(
                """
                        UPDATE crawler.crawler_job_result
                        SET status = :status, progress_pct = 5, started_at = COALESCE(started_at, NOW())
                        WHERE id = :id
                        """,
                new MapSqlParameterSource()
                        .addValue("id", resultId)
                        .addValue("status", ResultStatus.RUNNING.name()));
    }

    public int updateProgress(long resultId, int progressPct) {
        return jdbc.update(
                "UPDATE crawler.crawler_job_result SET progress_pct = :progress WHERE id = :id",
                new MapSqlParameterSource()
                        .addValue("id", resultId)
                        .addValue("progress", progressPct));
    }

    public int finishSuccess(long resultId, String resultPath, JsonNode preview, long durationMs) throws SQLException {
        return jdbc.update(
                """
                        UPDATE crawler.crawler_job_result SET
                            status = :status, progress_pct = 100,
                            result_path = :resultPath, result_preview = :preview,
                            finished_at = NOW(), duration_ms = :durationMs
                        WHERE id = :id
                        """,
                new MapSqlParameterSource()
                        .addValue("id", resultId)
                        .addValue("status", ResultStatus.SUCCESS.name())
                        .addValue("resultPath", resultPath)
                        .addValue("preview", JsonbUtils.toJsonb(preview))
                        .addValue("durationMs", durationMs));
    }

    public int finishFailed(long resultId, String failReason, long durationMs) {
        return jdbc.update(
                """
                        UPDATE crawler.crawler_job_result SET
                            status = :status, progress_pct = 100, fail_reason = :failReason,
                            finished_at = NOW(), duration_ms = :durationMs
                        WHERE id = :id
                        """,
                new MapSqlParameterSource()
                        .addValue("id", resultId)
                        .addValue("status", ResultStatus.FAILED.name())
                        .addValue("failReason", failReason)
                        .addValue("durationMs", durationMs));
    }

    public int cancelRunningByTaskId(long taskId, String reason) {
        return jdbc.update(
                """
                        UPDATE crawler.crawler_job_result SET
                            status = :status, fail_reason = :reason,
                            finished_at = NOW(), progress_pct = 100
                        WHERE task_id = :taskId AND status IN ('QUEUED', 'RUNNING')
                        """,
                new MapSqlParameterSource()
                        .addValue("taskId", taskId)
                        .addValue("status", ResultStatus.CANCELLED.name())
                        .addValue("reason", reason));
    }

    public boolean hasActiveExecution(long taskId) {
        String sql = """
                SELECT COUNT(*) FROM crawler.crawler_job_result
                WHERE task_id = :taskId AND status IN ('QUEUED', 'RUNNING')
                """;
        Long count = jdbc.queryForObject(sql, new MapSqlParameterSource("taskId", taskId), Long.class);
        return count != null && count > 0;
    }

    public long count(CrawlerResultQuery query) {
        StringBuilder sql = new StringBuilder("""
                SELECT COUNT(*) FROM crawler.crawler_job_result r
                JOIN crawler.crawler_task t ON t.id = r.task_id
                WHERE t.deleted = false
                """);
        MapSqlParameterSource params = buildFilter(query, sql);
        Long total = jdbc.queryForObject(sql.toString(), params, Long.class);
        return total == null ? 0L : total;
    }

    private String baseSelectSql() {
        return """
                SELECT r.id, r.task_id, t.name AS task_name, r.status, r.progress_pct,
                       r.fail_reason, r.result_path, r.result_preview::text AS result_preview,
                       r.started_at, r.finished_at, r.duration_ms, r.created_at
                FROM crawler.crawler_job_result r
                JOIN crawler.crawler_task t ON t.id = r.task_id
                """;
    }

    private MapSqlParameterSource buildFilter(CrawlerResultQuery query, StringBuilder sql) {
        MapSqlParameterSource params = new MapSqlParameterSource();
        if (query.getTaskId() != null) {
            sql.append(" AND r.task_id = :taskId ");
            params.addValue("taskId", query.getTaskId());
        }
        if (query.getStatus() != null && !query.getStatus().isBlank()) {
            sql.append(" AND r.status = :status ");
            params.addValue("status", query.getStatus());
        }
        return params;
    }

    private CrawlerResultVO mapVo(ResultSet rs, int rowNum) throws SQLException {
        CrawlerResultVO vo = new CrawlerResultVO();
        vo.setId(rs.getLong("id"));
        vo.setTaskId(rs.getLong("task_id"));
        vo.setTaskName(rs.getString("task_name"));
        vo.setStatus(rs.getString("status"));
        vo.setProgressPct(rs.getInt("progress_pct"));
        vo.setFailReason(rs.getString("fail_reason"));
        vo.setResultPath(rs.getString("result_path"));
        String preview = rs.getString("result_preview");
        if (preview != null) {
            vo.setResultPreview(JsonbUtils.parseJsonNode(preview));
        }
        vo.setStartedAt(toInstant(rs.getTimestamp("started_at")));
        vo.setFinishedAt(toInstant(rs.getTimestamp("finished_at")));
        int duration = rs.getInt("duration_ms");
        if (!rs.wasNull()) {
            vo.setDurationMs(duration);
        }
        vo.setCreatedAt(toInstant(rs.getTimestamp("created_at")));
        return vo;
    }

    private Instant toInstant(Timestamp ts) {
        return ts == null ? null : ts.toInstant();
    }
}
