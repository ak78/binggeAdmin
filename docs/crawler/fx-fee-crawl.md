# 银行/证券 汇率与手续费 — 爬虫需求（仅落结果）

> **状态：仅文档规划，后期实现（代码未开发）。**  
> **数据流**：采用 [B 方案（data-flow.md）](./data-flow.md) — 本文只定义**爬虫模块**范围；写入业务指定表由**同步需求**单独实现。

## 1. 业务目标（整体）

从银行、券商等 **API 或网页** 获取：

- 交易货币**兑换汇率**（即期/挂牌价等，按源站能力）
- **手续费**（汇款、换汇、跨境等，按源站展示）

用于比价、报价或风控；**持久化到业务指定表不在本文实现范围内**。

## 2. 爬虫模块范围（本需求）

### 2.1 纳入

| 项 | 说明 |
|----|------|
| 数据源 | REST/JSON API；或静态 HTML 页面（CSS 选择器 / JSON 内嵌） |
| 任务配置 | 每机构/每产品一条 `crawler_task`（或按 URL 区分） |
| 解析 | `crawl_rules` 映射为统一 `row_data` 快照 |
| 落库 | `crawler_job_result` + **批量写入 `crawler_result_item`** |
| 摘要 | `result_preview`：机构数、报价条数、失败数、抓取时间 |
| 调度 | Cron + 手动执行（沿用现有 `ResultOrchestrator`） |
| 鉴权 | `requestHeaders` / `authToken`（已有） |

### 2.2 不纳入（同步需求）

- 业务表 DDL（如 `fx_rate_quote`、`transfer_fee_rule`）
- UPSERT、唯一键冲突、与核心交易系统对齐
- 汇率单位换算、节假日生效规则
- 管理端「最新价」查询（读业务表）

## 3. 任务类型建议

| `type` 标签 | `target_url` | `crawl_rules` 要点 |
|-------------|--------------|-------------------|
| `FX_API` | 银行/券商汇率 API | `responseType: json`，`recordsPath`，字段映射 |
| `FX_PAGE` | 挂牌价网页 | `selectors` 或表格行选择器 |
| `FEE_API` / `FEE_PAGE` | 手续费说明 | 同上，映射 `fee` 结构 |

`type` 仍为标签，供同步服务过滤；**执行逻辑以 `crawl_rules` 为准**。

## 4. `crawl_rules` 契约（爬虫侧）

### 4.1 通用字段

```json
{
  "responseType": "json",
  "recordsPath": "$.data.rates",
  "snapshotSchema": "fx-fee-v1",
  "fieldMapping": {
    "institution": { "const": "ICBC" },
    "product": { "const": "FX_SPOT" },
    "fromCurrency": { "jsonPath": "$.from" },
    "toCurrency": { "jsonPath": "$.to" },
    "rate": { "jsonPath": "$.rate", "type": "decimal" },
    "feeAmount": { "jsonPath": "$.fee", "type": "decimal" },
    "feeCurrency": { "jsonPath": "$.feeCcy" },
    "effectiveAt": { "jsonPath": "$.time", "type": "datetime" }
  }
}
```

HTML 场景将 `jsonPath` 换为 `selector`（与现有 `selectors` 对齐），由执行器统一产出相同形状的 `row_data`。

### 4.2 单页多行

一次 HTTP 响应解析出**多行** `crawler_result_item`（例如币种对列表），每行 `row_index` 递增。

### 4.3 原始响应保留

每行 `row_data` 建议包含精简 `raw` 片段或 `result_path` 指向完整响应文件（大响应时），便于同步层排错与审计。

## 5. `row_data` 快照 schema（`fx-fee-v1`）

爬虫写入 `crawler_result_item.row_data` 的**规范形状**（同步层输入，非业务表最终列）：

```json
{
  "schema": "fx-fee-v1",
  "sourceType": "BANK_API",
  "institution": "ICBC",
  "product": "FX_SPOT",
  "fromCurrency": "USD",
  "toCurrency": "CNY",
  "rate": 7.2345,
  "fee": {
    "type": "FIXED",
    "amount": 25,
    "currency": "CNY",
    "description": "跨境汇款手续费"
  },
  "effectiveAt": "2026-05-17T10:00:00Z",
  "fetchedAt": "2026-05-17T10:05:12Z",
  "taskId": 101,
  "resultId": 5001,
  "rowIndex": 3,
  "raw": {}
}
```

| 字段 | 必填 | 说明 |
|------|------|------|
| `schema` | 是 | 固定 `fx-fee-v1`，同步层按版本路由 |
| `sourceType` | 是 | `BANK_API` / `BANK_PAGE` / `BROKER_API` 等 |
| `institution` | 是 | 机构代码（与同步层枚举一致） |
| `product` | 是 | 产品类型，如 `FX_SPOT`、`WIRE_TRANSFER` |
| `fromCurrency` / `toCurrency` | 汇率必填 | ISO 4217，如 `USD` |
| `rate` | 汇率行必填 | 数字，爬虫不做交叉盘换算 |
| `fee` | 手续费行必填 | `type`/`amount`/`currency`/`description` |
| `effectiveAt` | 否 | 源站标注的生效时间 |
| `fetchedAt` | 是 | 抓取完成时间（UTC ISO-8601） |
| `taskId` / `resultId` / `rowIndex` | 是 | 追溯 |
| `raw` | 否 | 原始片段 |

**一行一条业务含义**：一行即「某机构某产品某币种对的一条报价」或「一条手续费规则」；勿将多币种对塞入一行 JSON 数组（数组应拆多行 item）。

## 6. `result_preview` 摘要（示例）

```json
{
  "schema": "fx-fee-v1",
  "institution": "ICBC",
  "itemCount": 42,
  "rateCount": 30,
  "feeCount": 12,
  "failedParseCount": 0,
  "fetchedAt": "2026-05-17T10:05:12Z"
}
```

## 7. 执行器能力（待开发，相对现状）

当前 `CrawlerEngine` 仅单次 GET + 入口页探测。本场景需要：

| 能力 | 优先级 |
|------|--------|
| JSON 响应解析 + `recordsPath` 拆行 | P0 |
| 多行写入 `crawler_result_item` | P0 |
| HTML 表格/列表多行解析 | P1 |
| 请求间隔、失败行记录 | P1 |
| 大响应落盘 `result_path`，item 只存引用 | P2 |

**仍不实现**：业务表写入。

## 8. 同步需求（占位，单独立项）

同步服务建议能力（**不在 crawler 模块实现**）：

1. 订阅或轮询 `crawler_job_result.status = SUCCESS` 且未同步的记录。
2. 读取该 `result_id` 下全部 `crawler_result_item`（`schema = fx-fee-v1`）。
3. 校验必填字段、枚举映射、金额精度。
4. UPSERT 业务指定表，唯一键示例：`(institution, product, from_currency, to_currency, quote_time)`。
5. 维护 `sync_log`：`result_id`、`synced_at`、`status`、错误信息。
6. 支持按 `result_id` 重放，无需重爬。

业务表 DDL 与 API 由金融/交易模块 owner 提供。

## 9. 验收标准（仅爬虫）

1. 配置一条 `FX_API` 任务，指向 mock 或测试 API。
2. 执行成功后 `crawler_job_result.status = SUCCESS`。
3. `crawler_result_item` 存在 N 行，`row_data.schema = fx-fee-v1`，字段符合 §5。
4. **业务指定表中无要求**（同步未做时为空是正常的）。
5. 再次执行产生新 `result_id`，历史 item 仍可查（审计）。

## 10. 相关文档

- **P0 实现拆解**：[fx-fee-crawl-impl.md](./fx-fee-crawl-impl.md)
- 数据流与 B 方案：[data-flow.md](./data-flow.md)
- 爬虫模块：[../modules/crawler/README.md](../modules/crawler/README.md)
- 平台 DDL：[../platform/architecture-v1.md](../platform/architecture-v1.md)
