-- binggeAdmin 平台初始化
CREATE EXTENSION IF NOT EXISTS vector;

CREATE SCHEMA IF NOT EXISTS platform;
CREATE SCHEMA IF NOT EXISTS crawler;

COMMENT ON SCHEMA platform IS '平台级 Schema：系统配置等';
COMMENT ON SCHEMA crawler IS '爬虫业务模块 Schema';

CREATE TABLE platform.sys_config (
    id          BIGSERIAL PRIMARY KEY,
    config_key  VARCHAR(128) NOT NULL,
    config_value TEXT,
    remark      VARCHAR(256),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    CONSTRAINT uk_sys_config_key UNIQUE (config_key)
);

COMMENT ON TABLE platform.sys_config IS '平台系统配置表';
COMMENT ON COLUMN platform.sys_config.id IS '主键';
COMMENT ON COLUMN platform.sys_config.config_key IS '配置键';
COMMENT ON COLUMN platform.sys_config.config_value IS '配置值';
COMMENT ON COLUMN platform.sys_config.remark IS '备注说明';
COMMENT ON COLUMN platform.sys_config.created_at IS '创建时间';
COMMENT ON COLUMN platform.sys_config.updated_at IS '更新时间';

INSERT INTO platform.sys_config (config_key, config_value, remark)
VALUES ('app.name', 'binggeAdmin', '应用名称');
