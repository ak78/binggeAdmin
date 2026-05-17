-- 爬虫模块表结构（schema crawler 已在 platform V1 迁移中创建）

CREATE TABLE crawler.crawler_task (
    id                  BIGSERIAL PRIMARY KEY,
    name                VARCHAR(128) NOT NULL,
    type                VARCHAR(32),
    target_url          VARCHAR(2048) NOT NULL,
    auth_token_enc      TEXT,
    crawl_rules         JSONB NOT NULL DEFAULT '{}',
    cron_expr           VARCHAR(64),
    risk_check_enabled  BOOLEAN NOT NULL DEFAULT TRUE,
    force_bypass_robots BOOLEAN NOT NULL DEFAULT FALSE,
    task_status         VARCHAR(32) NOT NULL DEFAULT 'PENDING',
    created_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    deleted             BOOLEAN NOT NULL DEFAULT FALSE
);

COMMENT ON TABLE crawler.crawler_task IS '爬虫任务配置表：存储任务元数据、爬取规则与调度表达式';
COMMENT ON COLUMN crawler.crawler_task.id IS '任务主键';
COMMENT ON COLUMN crawler.crawler_task.name IS '任务名称';
COMMENT ON COLUMN crawler.crawler_task.type IS '任务类型（如 LIST、DETAIL、API）';
COMMENT ON COLUMN crawler.crawler_task.target_url IS '原始爬取目标 URL';
COMMENT ON COLUMN crawler.crawler_task.auth_token_enc IS '鉴权 Token，应用层加密后存储';
COMMENT ON COLUMN crawler.crawler_task.crawl_rules IS '爬取规则 JSON（选择器、分页、输出 schema 等）';
COMMENT ON COLUMN crawler.crawler_task.cron_expr IS 'Quartz 风格 6 位 Cron；为空则仅支持手动触发';
COMMENT ON COLUMN crawler.crawler_task.risk_check_enabled IS '是否执行 robots 等风控前置检查';
COMMENT ON COLUMN crawler.crawler_task.force_bypass_robots IS '用户确认后是否强制绕过 robots 禁止项';
COMMENT ON COLUMN crawler.crawler_task.task_status IS '任务状态：PENDING/RUNNING/PAUSED/FAILED/COMPLETED';
COMMENT ON COLUMN crawler.crawler_task.created_at IS '创建时间';
COMMENT ON COLUMN crawler.crawler_task.updated_at IS '最后更新时间';
COMMENT ON COLUMN crawler.crawler_task.deleted IS '是否逻辑删除';

CREATE INDEX idx_crawler_task_name ON crawler.crawler_task (name) WHERE deleted = false;
CREATE INDEX idx_crawler_task_status ON crawler.crawler_task (task_status) WHERE deleted = false;

CREATE TABLE crawler.crawler_job_result (
    id              BIGSERIAL PRIMARY KEY,
    task_id         BIGINT NOT NULL REFERENCES crawler.crawler_task(id),
    status          VARCHAR(32) NOT NULL DEFAULT 'QUEUED',
    progress_pct    INT NOT NULL DEFAULT 0,
    fail_reason     VARCHAR(1024),
    result_path     VARCHAR(1024),
    result_preview  JSONB,
    started_at      TIMESTAMPTZ,
    finished_at     TIMESTAMPTZ,
    duration_ms     INT,
    created_at      TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

COMMENT ON TABLE crawler.crawler_job_result IS '爬虫任务单次执行结果表：记录每次运行的状态、进度与产出路径';
COMMENT ON COLUMN crawler.crawler_job_result.id IS '执行结果主键';
COMMENT ON COLUMN crawler.crawler_job_result.task_id IS '关联的爬虫任务 ID';
COMMENT ON COLUMN crawler.crawler_job_result.status IS '结果状态：QUEUED/RUNNING/SUCCESS/FAILED/CANCELLED';
COMMENT ON COLUMN crawler.crawler_job_result.progress_pct IS '执行进度百分比 0-100';
COMMENT ON COLUMN crawler.crawler_job_result.fail_reason IS '失败或取消原因说明';
COMMENT ON COLUMN crawler.crawler_job_result.result_path IS '原始结果文件存储路径';
COMMENT ON COLUMN crawler.crawler_job_result.result_preview IS '结果预览 JSON（如前 N 行摘要）';
COMMENT ON COLUMN crawler.crawler_job_result.started_at IS '开始执行时间';
COMMENT ON COLUMN crawler.crawler_job_result.finished_at IS '结束执行时间';
COMMENT ON COLUMN crawler.crawler_job_result.duration_ms IS '执行耗时（毫秒）';
COMMENT ON COLUMN crawler.crawler_job_result.created_at IS '记录创建时间';

CREATE INDEX idx_job_result_task_started ON crawler.crawler_job_result (task_id, started_at DESC);
CREATE INDEX idx_job_result_status ON crawler.crawler_job_result (status);

CREATE TABLE crawler.crawler_result_item (
    id          BIGSERIAL PRIMARY KEY,
    result_id   BIGINT NOT NULL REFERENCES crawler.crawler_job_result(id) ON DELETE CASCADE,
    row_index   INT NOT NULL,
    row_data    JSONB NOT NULL,
    embedding   vector(1536),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

COMMENT ON TABLE crawler.crawler_result_item IS '爬虫结构化结果行表：单次执行解析后的逐行数据';
COMMENT ON COLUMN crawler.crawler_result_item.id IS '结果行主键';
COMMENT ON COLUMN crawler.crawler_result_item.result_id IS '所属执行结果 ID';
COMMENT ON COLUMN crawler.crawler_result_item.row_index IS '行序号';
COMMENT ON COLUMN crawler.crawler_result_item.row_data IS '该行结构化 JSON 数据';
COMMENT ON COLUMN crawler.crawler_result_item.embedding IS '可选文本向量，用于相似检索';
COMMENT ON COLUMN crawler.crawler_result_item.created_at IS '入库时间';

CREATE INDEX idx_result_item_result ON crawler.crawler_result_item (result_id, row_index);
