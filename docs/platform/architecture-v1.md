# binggeAdmin 平台架构文档 V1

> 个人后台管理系统终版架构说明。本文档描述目标态实现规范，不含历史版本与迁移说明。

---

## 1. 项目定位

| 项 | 说明 |
|----|------|
| 项目名称 | **binggeAdmin** |
| 类型 | 个人后台管理系统 |
| 使用场景 | 单人使用，数据量适中，查询可采用 JOIN |
| 扩展方式 | 平台壳 + 多业务模块；当前首个模块为 **爬虫（crawler）** |
| 代理 | 不使用；任务与 API 均不涉及代理配置 |

---

## 2. 技术栈

### 2.1 后端

| 技术 | 版本/说明 |
|------|-----------|
| Java | 17 |
| Spring Boot | 3.3.4 |
| 构建 | Maven（多模块） |
| AI | Spring AI + 阿里通义千问（DashScope / Qwen） |
| 数据库 | PostgreSQL + pgvector |
| 迁移 | Flyway（按模块分目录） |
| 调度 | `ThreadPoolTaskScheduler` + 每任务 `ScheduledFuture` |
| API 文档 | SpringDoc OpenAPI（按模块分 tag） |

### 2.2 前端

| 技术 | 说明 |
|------|------|
| Vue | 3（Composition API） |
| 语言 | TypeScript |
| 构建 | Vite |
| UI | Element Plus |
| 脚手架 | vue-element-admin（布局、侧边栏、路由、TagsView） |

---

## 3. 仓库结构

```
binggeAdmin/
├── README.md
├── docs/
│   ├── platform/
│   │   ├── architecture-v1.md      # 本文档
│   │   ├── tech-stack.md           # 可选：依赖清单
│   │   └── adding-new-module.md    # 新模块接入清单
│   └── modules/
│       └── crawler/
│           ├── README.md           # 爬虫功能说明
│           ├── api.md              # 爬虫 API
│           └── database.md         # 爬虫 DDL / ER
├── backend/
│   ├── pom.xml                     # 父 POM
│   ├── bingge-admin-platform/      # 平台核心（启动类、通用能力）
│   ├── bingge-admin-module-crawler/ # 爬虫业务模块
│   └── bingge-admin-start/         # 可运行装配（依赖 platform + 各 module，打包入口）
└── frontend/
    └── bingge-admin-web/           # 前端 SPA
```

### 3.1 后端 Maven 模块

**父工程** `bingge-admin`（`com.bingge:bingge-admin`）

| 模块 | Artifact | 职责 |
|------|----------|------|
| 平台核心 | `bingge-admin-platform` | 启动类、全局配置、统一响应、异常处理、Flyway 入口、`TaskScheduler` Bean、Spring AI 基础配置 |
| 爬虫模块 | `bingge-admin-module-crawler` | 爬虫 Controller / Service / Repository / 调度注册 / 引擎 / 风控 |

**依赖方向**：`module-crawler` → `platform`；模块之间互不依赖。

**包命名**：

- 平台：`com.bingge.admin.platform`
- 爬虫：`com.bingge.admin.module.crawler`

**启动类**（位于 platform）：

```java
@SpringBootApplication(scanBasePackages = "com.bingge.admin")
public class BinggeAdminApplication { }
```

### 3.2 前端目录约定

业务代码统一放在 `modules/{模块名}/` 下：

```
frontend/bingge-admin-web/src/
├── api/modules/crawler/
├── views/modules/crawler/
├── router/modules/crawler.ts
└── types/modules/crawler.d.ts
```

---

## 4. 平台与模块职责

### 4.1 平台（platform）提供

| 能力 | 说明 |
|------|------|
| 统一响应体 | `R<T>`（code、message、data） |
| 全局异常处理 | `@RestControllerAdvice` |
| 分页模型 | `PageQuery`、`PageResult<T>` |
| 调度基础设施 | `ThreadPoolTaskScheduler` Bean |
| 数据库 | 单库 `bingge_admin`，多 schema |
| AI 基础设施 | Spring AI + DashScope 配置；模块注入 `ChatClient` |
| 日志 | MDC 建议带 `module=crawler` 等标识 |
| 健康检查 | `/api/platform/health`（可选） |

### 4.2 爬虫模块（crawler）提供

| 能力 | 说明 |
|------|------|
| 任务 CRUD | 配置、Cron、规则、鉴权等 |
| 结果流水线 | 单次爬取产生 `crawler_job_result` |
| 调度 | `CrawlerScheduleRegistry`：每任务一个 `ScheduledFuture` |
| 停止 | 单任务停止、批量停止 |
| 风控 | robots.txt 检查、预验证 |
| AI 填表 | 仅解析并返回创建页表单字段，**不自动创建任务** |
| 导出 | 结果 Excel / CSV |

### 4.3 新模块接入（规范）

新增模块时复制以下清单：

1. 后端：`bingge-admin-module-{name}`，包 `com.bingge.admin.module.{name}`
2. API 前缀：`/api/modules/{name}/`
3. DB：PostgreSQL schema `{name}`，Flyway 目录 `db/migration/{name}/`
4. 前端：`api/views/router/types` 均在 `modules/{name}/`
5. 文档：`docs/modules/{name}/`
6. 配置：`bingge.admin.modules.{name}.enabled`

**禁止**：模块间数据库外键；跨模块优先通过 API 或平台事件（个人项目通常不需要）。

---

## 5. API 规范

### 5.1 URL 约定

| 层级 | 模式 | 示例 |
|------|------|------|
| 平台 | `/api/platform/**` | `/api/platform/health` |
| 业务模块 | `/api/modules/{module}/**` | `/api/modules/crawler/tasks` |

### 5.2 爬虫模块 API 一览

| 方法 | 路径 | 中文描述 |
|------|------|----------|
| GET | `/api/modules/crawler/tasks` | 分页查询爬虫任务列表（JOIN 最新 result；支持类型、名称、地址模糊搜索及状态筛选） |
| POST | `/api/modules/crawler/tasks` | 创建爬虫任务（用户提交创建页表单后落库并注册调度） |
| GET | `/api/modules/crawler/tasks/{id}` | 查询任务配置明细 |
| PUT | `/api/modules/crawler/tasks/{id}` | 更新任务配置（变更 Cron 时重注册调度） |
| DELETE | `/api/modules/crawler/tasks/{id}` | 逻辑删除任务并取消调度 |
| POST | `/api/modules/crawler/tasks/{id}/stop` | 停止单个任务（暂停调度并取消进行中的 result） |
| POST | `/api/modules/crawler/tasks/batch-stop` | 批量停止任务 |
| POST | `/api/modules/crawler/tasks/{id}/start` | 手动触发单次爬取 |
| POST | `/api/modules/crawler/tasks/validate` | 预爬虫验证（robots、可达性、规则试跑） |
| GET | `/api/modules/crawler/results` | 分页查询全部执行结果（跨任务；含任务名称等 JOIN 字段） |
| GET | `/api/modules/crawler/results/{id}` | 查询单次结果详情 |
| GET | `/api/modules/crawler/results/{id}/export` | 导出单次结果（Excel / CSV） |
| GET | `/api/modules/crawler/tasks/{id}/results` | 查询指定任务下的历史结果列表 |
| POST | `/api/modules/crawler/ai/parse` | AI 解析用户需求并返回创建页表单字段（不写库、不创建任务） |

### 5.3 创建任务流程

```
路径 A（AI 辅助）：
  对话 → POST .../ai/parse → 回填表单 → 用户修改 → [可选] validate → 用户点击保存 → POST .../tasks

路径 B（纯手动）：
  填写表单 → [可选] validate → 用户点击保存 → POST .../tasks
```

AI **不会**自动调用创建接口；保存必须由用户显式触发。

---

## 6. 前端设计

### 6.1 菜单与路由

```
binggeAdmin（侧边栏）
├── 首页                    /dashboard
└── 爬虫管理                /crawler
    ├── 任务列表            /crawler/tasks
    ├── 任务结果            /crawler/results
    ├── 新增任务（隐藏）     /crawler/tasks/create
    └── 任务详情（隐藏）     /crawler/tasks/:taskId
```

**路由模块文件**：`src/router/modules/crawler.ts`

**详情页高亮**：`/crawler/tasks/{taskId}?resultId={id}` → 加载历史结果列表后对 `resultId` 行高亮并滚动定位。

### 6.2 页面与组件（Element Plus）

| 页面 | 路由 | 主要组件 | 功能要点 |
|------|------|----------|----------|
| 任务列表 | `/crawler/tasks` | `el-table`、`el-pagination`、`el-form` | 筛选；多选批量停止；行内单任务停止；展示最新 result 状态与进度 |
| 任务结果 | `/crawler/results` | `el-table`、`el-pagination` | 点击行跳转详情并带 `resultId` |
| 新增任务 | `/crawler/tasks/create` | `el-card` + `el-form` | 顶部可选 AI 对话区；表单含验证与保存；AI 仅填表 |
| 任务详情 | `/crawler/tasks/:taskId` | `el-card` / `el-tabs` | 上：配置编辑；下：历史 result 列表（支持高亮） |

**状态展示**：统一使用 `el-tag` + 状态中文映射。

### 6.3 前端 API 封装路径

与后端一致，基址 `/api`，开发环境 Vite 代理至 Spring Boot（如 `localhost:8080`）。

```env
VITE_APP_TITLE=binggeAdmin
VITE_APP_BASE_API=/api
```

---

## 7. 数据库设计（PostgreSQL）

### 7.1 库与 Schema

- 数据库名：`bingge_admin`
- 扩展：`CREATE EXTENSION IF NOT EXISTS vector;`
- Schema：`platform`（平台预留）、`crawler`（爬虫）

Flyway 目录：

```
classpath:db/migration/platform
classpath:db/migration/crawler
```

### 7.2 ER 图

```mermaid
erDiagram
    CRAWLER_TASK ||--o{ CRAWLER_JOB_RESULT : "一个任务产生多次执行结果"
    CRAWLER_JOB_RESULT ||--o{ CRAWLER_RESULT_ITEM : "一次结果包含多行结构化数据"

    CRAWLER_TASK {
        bigint id PK "任务主键"
        varchar name "任务名称"
        varchar type "任务类型"
        varchar target_url "原始爬取地址"
        text auth_token_enc "鉴权 Token（加密存储）"
        jsonb crawl_rules "爬取规则 JSON"
        varchar cron_expr "Cron 表达式（6 位秒级）"
        boolean risk_check_enabled "是否开启风控检查"
        boolean force_bypass_robots "是否强制绕过 robots"
        varchar task_status "任务状态"
        timestamptz created_at "创建时间"
        timestamptz updated_at "更新时间"
        boolean deleted "逻辑删除标记"
    }

    CRAWLER_JOB_RESULT {
        bigint id PK "结果主键"
        bigint task_id FK "所属任务 ID"
        varchar status "结果状态"
        int progress_pct "进度 0-100"
        varchar fail_reason "失败原因"
        varchar result_path "结果文件路径"
        jsonb result_preview "结果预览 JSON"
        timestamptz started_at "开始时间"
        timestamptz finished_at "结束时间"
        int duration_ms "耗时（毫秒）"
        timestamptz created_at "记录创建时间"
    }

    CRAWLER_RESULT_ITEM {
        bigint id PK "结果行主键"
        bigint result_id FK "所属结果 ID"
        int row_index "行序号"
        jsonb row_data "结构化行数据"
        vector embedding "可选向量（pgvector）"
        timestamptz created_at "入库时间"
    }
```

### 7.3 DDL

```sql
CREATE EXTENSION IF NOT EXISTS vector;

CREATE SCHEMA IF NOT EXISTS platform;
CREATE SCHEMA IF NOT EXISTS crawler;

-- ==================== crawler.crawler_task ====================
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

-- ==================== crawler.crawler_job_result ====================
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

-- ==================== crawler.crawler_result_item ====================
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
COMMENT ON COLUMN crawler.crawler_result_item.embedding IS '可选文本向量，用于相似检索（维度与 Embedding 模型一致）';
COMMENT ON COLUMN crawler.crawler_result_item.created_at IS '入库时间';

CREATE INDEX idx_result_item_result ON crawler.crawler_result_item (result_id, row_index);
```

### 7.4 列表查询（JOIN 最新 result）

```sql
SELECT t.id, t.name, t.type, t.target_url, t.task_status,
       r.id AS latest_result_id,
       r.status AS latest_result_status,
       r.progress_pct AS latest_progress_pct,
       r.started_at AS latest_result_started_at
FROM crawler.crawler_task t
LEFT JOIN LATERAL (
    SELECT id, status, progress_pct, started_at
    FROM crawler.crawler_job_result
    WHERE task_id = t.id
    ORDER BY started_at DESC NULLS LAST
    LIMIT 1
) r ON true
WHERE t.deleted = false
ORDER BY t.updated_at DESC;
```

### 7.5 状态枚举

**任务 `task_status`**

| 值 | 中文 |
|----|------|
| PENDING | 待开始 |
| RUNNING | 进行中 |
| PAUSED | 已暂停 |
| FAILED | 最近一次结果失败 |
| COMPLETED | 最近一次结果成功 |

**结果 `status`**

| 值 | 中文 |
|----|------|
| QUEUED | 排队中 |
| RUNNING | 执行中 |
| SUCCESS | 成功 |
| FAILED | 失败 |
| CANCELLED | 已取消 |

---

## 8. 任务调度

### 8.1 机制

- Bean：`ThreadPoolTaskScheduler`（平台配置，如 `poolSize=8`）
- 注册表：`CrawlerScheduleRegistry`（`ConcurrentHashMap<Long, ScheduledFuture<?>>`）
- 触发器：`CronTrigger`（6 位秒级，与 `cron_expr` 一致）
- 每次触发：调用 `ResultOrchestrator.runOnce(taskId)` 产生新的 `crawler_job_result`

### 8.2 生命周期

| 事件 | 动作 |
|------|------|
| 创建任务且 `cron_expr` 非空 | `schedule(taskId)` |
| 更新 `cron_expr` | `cancel` → `schedule` |
| `POST .../stop` 或 `batch-stop` | `cancel`；进行中 result → `CANCELLED`；`task_status` → `PAUSED` |
| 逻辑删除任务 | `cancel` |
| 应用启动 | 扫描 `deleted=false AND task_status<>'PAUSED' AND cron_expr IS NOT NULL` 的任务并注册 |

### 8.3 停止任务逻辑

**单任务停止** `POST /api/modules/crawler/tasks/{id}/stop`：

1. `CrawlerScheduleRegistry.cancel(taskId)`
2. 将该任务 `status=RUNNING` 的 result 更新为 `CANCELLED`
3. `task_status = PAUSED`

**批量停止** `POST /api/modules/crawler/tasks/batch-stop`：请求体 `{ "taskIds": [1, 2, 3] }`，对每个 id 执行上述逻辑。

---

## 9. 爬虫引擎与风控

### 9.1 执行流水线

```
runOnce(taskId)
  → INSERT crawler_job_result (QUEUED → RUNNING)
  → RiskControlService.preCheck（若 risk_check_enabled）
  → CrawlerEngine 直连抓取（无代理）
  → 解析写入 crawler_result_item + result_path / result_preview
  → 更新 result 状态；同步 task_status
```

### 9.2 风控

| 检查项 | 行为 |
|--------|------|
| robots.txt | 默认开启；禁止且未勾选「强制绕过」则 validate 拦截、执行前失败 |
| 可达性 | 对 target_url 做可达性探测 |
| 规则试跑 | 对首页试跑 selector，结果写入 validate 响应 |

### 9.3 预验证接口

`POST /api/modules/crawler/tasks/validate`：不入库，返回 `passed`、`warnings`、`errors`。

---

## 10. AI（Spring AI + Qwen）

### 10.1 配置示例

```yaml
spring:
  ai:
    dashscope:
      api-key: ${DASHSCOPE_API_KEY}
      chat:
        options:
          model: qwen-plus

bingge:
  admin:
    modules:
      crawler:
        enabled: true
        ai:
          model: qwen-plus
```

### 10.2 职责边界

| 接口 | 行为 |
|------|------|
| `POST .../ai/parse` | 调用 Qwen，将自然语言映射为创建页表单 JSON |
| `POST .../tasks` | 仅用户保存时由前端调用，后端落库 |

**可映射字段**：`name`、`targetUrl`、`authToken`、`cronExpr`、`crawlRules`、`riskCheckEnabled`、`forceBypassRobots`。

**System Prompt 要点**：

- 输出上述字段的 JSON；Cron 示例：「每天早上 8 点」→ `0 0 8 * * ?`
- 不输出 proxy 相关字段
- 明确告知：仅辅助填表，需用户点击保存才创建任务

### 10.3 响应结构

```json
{
  "fields": {
    "name": "示例任务",
    "targetUrl": "https://example.com",
    "authToken": null,
    "cronExpr": "0 0 8 * * ?",
    "crawlRules": {},
    "riskCheckEnabled": true,
    "forceBypassRobots": false
  },
  "confidence": { "cronExpr": 0.92 },
  "missingFields": [],
  "hints": ["请确认 Cron 是否符合预期"]
}
```

### 10.4 pgvector（可选能力）

| 用途 | 说明 |
|------|------|
| 规则相似推荐 | 对历史 `crawl_rules` 做 embedding，辅助 AI 填表 |
| 结果语义检索 | `crawler_result_item.embedding` 支持相似行查询 |

Embedding 模型与 `vector(1536)` 维度需一致（如 DashScope text-embedding 系列）。

---

## 11. 配置规范

```yaml
spring:
  datasource:
    url: jdbc:postgresql://localhost:5432/bingge_admin
  flyway:
    locations: classpath:db/migration/platform,classpath:db/migration/crawler

bingge:
  admin:
    modules:
      crawler:
        enabled: true
```

| 配置前缀 | 含义 |
|----------|------|
| `bingge.admin.modules.crawler` | 爬虫模块开关与子配置 |
| `bingge.admin.modules.{name}` | 未来模块同类配置 |

---

## 12. 后端包结构（爬虫模块示例）

```
com.bingge.admin.module.crawler
├── web/
│   ├── CrawlerTaskController.java
│   ├── CrawlerResultController.java
│   └── CrawlerAiController.java
├── service/
│   ├── CrawlerTaskService.java
│   ├── ResultOrchestrator.java
│   └── AiFormParseService.java
├── schedule/
│   └── CrawlerScheduleRegistry.java
├── engine/
│   └── CrawlerEngine.java
├── risk/
│   └── RiskControlService.java
├── repository/
└── domain/
```

---

## 13. 文档体系

```
docs/
├── platform/
│   └── architecture-v1.md       # 平台架构（本文档）
└── modules/
    └── crawler/
        ├── README.md            # 功能说明
        ├── api.md               # API 明细（可与 §5.2 同步）
        └── database.md          # DDL / ER（可与 §7 同步）
```

模块文档自包含；平台文档只描述共性与规范。

---

## 14. 实施顺序建议

| 阶段 | 内容 |
|------|------|
| P0 | Monorepo 骨架、platform 启动、Flyway、统一 `R<T>`、前端脚手架与首页 |
| P1 | crawler 模块：DDL、Task/Result CRUD、JOIN 列表、前端四页 |
| P2 | 调度注册、runOnce 流水线、stop / batch-stop |
| P3 | validate、导出、详情 resultId 高亮 |
| P4 | Spring AI Qwen `ai/parse`、创建页联调 |
| P5 | pgvector embedding（可选） |

---

## 15. 命名速查

| 类型 | 规范 | 爬虫示例 |
|------|------|----------|
| 项目 | binggeAdmin | — |
| Maven 模块 | `bingge-admin-module-{name}` | `bingge-admin-module-crawler` |
| Java 包 | `com.bingge.admin.module.{name}` | `...module.crawler` |
| API | `/api/modules/{name}/` | `/api/modules/crawler/` |
| DB Schema | `{name}` | `crawler` |
| 表前缀 | 模块内语义命名 | `crawler_task`、`crawler_job_result` |
| 前端目录 | `modules/{name}/` | `modules/crawler/` |
| OpenAPI Tag | 模块中文名 | `爬虫模块` |

---

*文档版本：V1（终版）*
