# 银行/证券 汇率·手续费 — 爬虫 P0 实现拆解

> **状态：仅文档规划，后期实现（代码未开发）。**  
> 需求范围见 [fx-fee-crawl.md](./fx-fee-crawl.md)；数据流见 [data-flow.md](./data-flow.md)。  
> **本迭代只做爬虫落库，不做业务表同步。**

## 1. P0 交付目标

一次任务执行后：

1. 请求 `target_url`（JSON API 为主）。
2. 按 `crawl_rules` 拆成多行 `fx-fee-v1` 快照。
3. 批量写入 `crawler.crawler_result_item`。
4. `crawler_job_result.result_preview` 写入摘要。
5. 管理端可查看结果行列表（复用或扩展现有结果详情）。

---

## 2. 迭代计划

```mermaid
flowchart LR
  I1["① Repository 批量写入"] --> I2["② JSON 解析引擎"]
  I2 --> I3["③ 编排接入 + 分发"]
  I3 --> I4["④ 结果 API + 前端"]
  I4 --> I5["⑤ 测试与 mock"]
```

| 迭代 | 交付 | 估时 |
|------|------|------|
| ① | `CrawlerResultItemRepository.batchInsert` | 0.5d |
| ② | `FxFeeSnapshotExtractor` + `crawl_rules` 解析 | 2d |
| ③ | `CrawlerEngine` 分发 / `JsonSnapshotCrawlExecutor` | 1d |
| ④ | 结果行查询 API + 详情页表格 | 1d |
| ⑤ | 单元测试 + mock API 验收 | 1d |

**合计约 5～6 人天。**

---

## 3. 后端任务清单

### 3.1 迭代 ① — `crawler_result_item` 写入

**文件**：`CrawlerResultItemRepository.java`

| 任务 | 说明 |
|------|------|
| `batchInsert(long resultId, List<JsonNode> rows)` | 单事务批量 INSERT，`row_index` 从 0 递增 |
| `countByResultId(long resultId)` | 摘要统计用 |
| `deleteByResultId(long resultId)` | 可选；重跑前清理（P0 可不做） |

SQL 示例：

```sql
INSERT INTO crawler.crawler_result_item (result_id, row_index, row_data)
VALUES (:resultId, :rowIndex, CAST(:rowData AS jsonb))
```

**依赖**：`JsonbUtils` 已有。

---

### 3.2 迭代 ② — JSON 快照提取

**新建包**：`com.bingge.admin.module.crawler.engine.snapshot`

| 类 | 职责 |
|----|------|
| `CrawlRulesSnapshotConfig` | 解析 `responseType`、`recordsPath`、`snapshotSchema`、`fieldMapping` |
| `JsonPathLite` | 轻量 JSONPath（`$.a.b`、`$[0]`、`$.data[*]`）；或引入 `jayway json-path`（二选一，文档注明） |
| `FieldMappingResolver` | 支持 `{ "const": "ICBC" }`、`{ "jsonPath": "$.rate", "type": "decimal" }` |
| `FxFeeSnapshotExtractor` | 输入：HTTP body + rules + 上下文 → 输出：`List<ObjectNode>` 符合 `fx-fee-v1` |
| `SnapshotContext` | `taskId`, `resultId`, `fetchedAt`（Instant） |

**核心流程**：

```text
body (JSON)
  → recordsPath 定位数组/对象列表
  → 对每个 record 应用 fieldMapping
  → 填充 schema / fetchedAt / taskId / resultId / rowIndex
  → 校验必填（institution, product, rate 或 fee 二选一）
  → 失败行记入 preview.failures，不中断整任务（可配置）
```

**`crawl_rules` 触发条件**（编排层判断）：

```java
rules.has("snapshotSchema") && "fx-fee-v1".equals(rules.get("snapshotSchema").asText())
// 或
"json".equalsIgnoreCase(rules.path("responseType").asText(""))
```

**P0 不支持**：HTML 表格多行（放 P1，复用 `CrawlerRuleProbe` 扩展）。

---

### 3.3 迭代 ③ — 执行编排接入

**文件**：`CrawlerEngine.java`、`ResultOrchestrator.java`（小改）

| 任务 | 说明 |
|------|------|
| 抽取 `JsonSnapshotCrawlExecutor` | 负责：fetch → 落盘 raw（可选）→ extract → batchInsert → build preview |
| `CrawlerEngine.crawl` 分发 | `fx-fee-v1` / `responseType=json` → `JsonSnapshotCrawlExecutor`；否则走现有 HTML 单页逻辑 |
| 进度 | `updateProgress(30)` fetch 后；`50` 解析后；`80` insert 后 |
| `result_path` | 保留完整 JSON 文件 `result-{id}.json`（便于审计） |

**`result_preview` 结构**（与 [fx-fee-crawl.md](./fx-fee-crawl.md) §6 一致）：

```json
{
  "schema": "fx-fee-v1",
  "itemCount": 42,
  "rateCount": 30,
  "feeCount": 12,
  "failedParseCount": 0,
  "failures": []
}
```

**禁止**：本迭代任何业务表 Repository 注入。

---

### 3.4 迭代 ④ — API 与前端

**后端**

| 端点 | 说明 |
|------|------|
| 已有 `GET .../results/{id}` | 扩展 VO：含 `items` 分页或 `itemsPreview`（前 20 行） |
| `GET .../results/{id}/items?page=&size=` | 可选专用端点，返回 `row_index` + `row_data` |

**文件**：`CrawlerTaskController.java`、`CrawlerResultVO` / 新 `CrawlerResultItemVO`

**前端**

| 文件 | 改动 |
|------|------|
| `views/modules/crawler/task/detail.vue` 或结果详情 | 增加「结构化行」`el-table`，列动态来自 `row_data` 键 |
| `api/modules/crawler/task.ts` | `fetchResultItems(resultId, page)` |
| 任务表单 / `crawlRules` | P0 可先用 JSON 文本框编辑 `fieldMapping`；后续再做专用表单 |

**任务 `type` 建议值**：`FX_API`、`FEE_API`（仅标签，下拉可选）。

---

### 3.5 迭代 ⑤ — 测试与验收

**单元测试**

| 类 | 用例 |
|----|------|
| `JsonPathLiteTest` | 嵌套对象、数组、`$[*]` |
| `FxFeeSnapshotExtractorTest` | mock JSON fixture → 行数、必填字段、`rate`/`fee` |
| `CrawlerResultItemRepositoryTest` | 集成测试（Testcontainers PG 或 H2 若已配置） |

**Mock API**（`src/test/resources/fixtures/fx/icbc-rates.json`）

```json
{
  "data": {
    "rates": [
      { "from": "USD", "to": "CNY", "rate": 7.23, "time": "2026-05-17T10:00:00Z" }
    ]
  }
}
```

**验收步骤**：见 [fx-fee-crawl.md](./fx-fee-crawl.md) §9。

---

## 4. 建议新增/修改文件一览

```text
backend/bingge-admin-module-crawler/src/main/java/com/bingge/admin/module/crawler/
  engine/
    CrawlerEngine.java                          # 修改：分发
    JsonSnapshotCrawlExecutor.java              # 新建
    snapshot/
      CrawlRulesSnapshotConfig.java             # 新建
      FieldMappingResolver.java                 # 新建
      FxFeeSnapshotExtractor.java             # 新建
      JsonPathLite.java                         # 新建
      SnapshotContext.java                      # 新建
  repository/
    CrawlerResultItemRepository.java            # 修改：batchInsert
  dto/
    CrawlerResultItemVO.java                    # 新建（可选）
  web/
    CrawlerTaskController.java                  # 修改：items 接口

backend/.../src/test/java/.../snapshot/          # 新建测试

frontend/bingge-admin-web/src/
  api/modules/crawler/task.ts                   # 修改
  views/modules/crawler/.../detail.vue        # 修改：结果行表格
```

---

## 5. `crawl_rules` 示例（可直接用于联调）

```json
{
  "responseType": "json",
  "snapshotSchema": "fx-fee-v1",
  "recordsPath": "$.data.rates",
  "fieldMapping": {
    "sourceType": { "const": "BANK_API" },
    "institution": { "const": "ICBC" },
    "product": { "const": "FX_SPOT" },
    "fromCurrency": { "jsonPath": "$.from", "type": "string" },
    "toCurrency": { "jsonPath": "$.to", "type": "string" },
    "rate": { "jsonPath": "$.rate", "type": "decimal" },
    "effectiveAt": { "jsonPath": "$.time", "type": "datetime" }
  }
}
```

---

## 6. 后续（非 P0）

| 项 | 说明 |
|----|------|
| HTML 表格多行 | `responseType: html` + `rowSelector` |
| 预验证 | `validate` 接口对 JSON 样例跑 1 条 preview |
| 同步模块 | 读 `result_id` → 业务表 UPSERT（独立需求） |
| 可视化 mapping 表单 | 替代 JSON 手填 |

---

## 7. 相关文档

- [fx-fee-crawl.md](./fx-fee-crawl.md) — 需求与 `row_data` 契约
- [data-flow.md](./data-flow.md) — B 方案职责边界
- [../modules/crawler/README.md](../modules/crawler/README.md)
