# 爬虫数据流与职责边界（B 方案）

> **状态：架构约定（已采纳），具体能力按场景文档分期实现。**  
> **已采纳方案**：爬虫模块**仅负责抓取并落爬虫域结果**；写入业务「指定表」由**独立同步需求**实现，不在爬虫模块内直接耦合业务 DDL。

## 1. 分层

```text
┌──────────────────┐
│ 爬虫任务配置      │  target_url、crawl_rules、Cron、请求头
└────────┬─────────┘
         │ runOnce / 调度
         v
┌──────────────────┐
│ 爬虫执行层        │  HTTP / 解析 → 规范化快照
└────────┬─────────┘
         │ 只写爬虫 schema
         v
┌──────────────────────────────────────────────┐
│ crawler.crawler_job_result                    │
│   status, progress_pct, result_preview, …     │
│ crawler.crawler_result_item                   │
│   row_data（业务无关的「抓取快照」JSON）         │
└────────┬─────────────────────────────────────┘
         │ 独立需求：同步 / ETL（不在 crawler 模块实现）
         v
┌──────────────────┐
│ 业务库指定表      │  如 fx_rate_quote、transfer_fee_rule
└──────────────────┘
```

## 2. 职责划分

| 层级 | 负责方 | 做什么 | 不做什么 |
|------|--------|--------|----------|
| **爬虫模块** | `bingge-admin-module-crawler` | 拉取 API/网页；解析为统一 `row_data`；写入 `crawler_result_item`；更新 `result_preview` 摘要 | 不依赖证券/银行等业务包；不 INSERT/UPDATE 业务指定表 |
| **同步模块** | 独立需求（建议新业务模块或 platform job） | 读取 `result_id` / `row_data`；校验、映射、去重；UPSERT 业务表；记录 `crawler_result_id` 追溯 | 不负责 HTTP 抓取与 robots |
| **业务表** | 金融/交易等领域模块 | 定义唯一键、索引、对外查询 API | — |

## 3. 爬虫域表语义

| 表 | 用途 |
|----|------|
| `crawler_task` | 任务配置（含 `crawl_rules`） |
| `crawler_job_result` | 单次执行：状态、进度、`result_preview`（摘要，非全量业务数据） |
| `crawler_result_item` | 结构化行：每次抓取产生的**快照**，一行一条报价/一条手续费规则等 |

`row_data` 是**抓取时刻的规范化快照**，不是业务表的最终形态；字段名、枚举、单位换算由同步层处理。

## 4. 状态与重试

| 场景 | 建议 |
|------|------|
| 抓取失败 | `crawler_job_result.status = FAILED`，不写 item 或写失败占位行 |
| 抓取成功、同步未做 | 爬虫侧 `SUCCESS`；业务表无新数据（正常） |
| 抓取成功、同步失败 | 爬虫仍 `SUCCESS`；同步侧记 `sync_status=FAILED`，**可仅重跑同步** |
| 映射规则变更 | 对历史 `result_id` 重放同步，**无需重爬** |

## 5. 模块依赖原则

```text
业务模块  ──读取──>  crawler_result_item（或通过同步服务）
crawler  ──X──>  业务表 Repository / 业务 Entity
```

爬虫模块的 `pom.xml` **不得**依赖银行、证券等业务子模块。

## 6. 场景文档

| 场景 | 爬虫范围文档 | 业务同步 |
|------|--------------|----------|
| 银行/证券 汇率、手续费 | [fx-fee-crawl.md](./fx-fee-crawl.md) | 单独需求 |
| 小说榜单下载 | [mvp-novel-crawl.md](./mvp-novel-crawl.md) | 一般不写业务表（文件 zip 即产出） |

## 7. 相关文档

- 爬虫模块说明：[../modules/crawler/README.md](../modules/crawler/README.md)
- 平台架构（DDL）：[../platform/architecture-v1.md](../platform/architecture-v1.md)
