# 爬虫模块（crawler）

binggeAdmin 首个业务模块，提供 AI 辅助配置的网页爬虫管理能力。

## 数据流原则（B 方案）

爬虫**只写入** `crawler_job_result` / `crawler_result_item`（抓取快照），**不直接写入**业务库指定表。业务表同步由独立需求实现。详见 [数据流与职责边界](../../crawler/data-flow.md)。

## 场景规划文档（后期实现）

以下仅为需求与设计记录，**当前代码未按文档全部落地**：

| 文档 | 说明 |
|------|------|
| [fx-fee-crawl.md](../../crawler/fx-fee-crawl.md) | 银行/证券 汇率·手续费（仅爬虫落结果） |
| [fx-fee-crawl-impl.md](../../crawler/fx-fee-crawl-impl.md) | 上项 P0 实现拆解 |
| [mvp-novel-crawl.md](../../crawler/mvp-novel-crawl.md) | 小说榜单爬取 MVP |

## 功能范围

- 任务列表：分页、筛选、展示最新 result 状态与进度
- 任务结果：全局 result 流水线视图
- 新增任务：可选 Qwen AI 填表 + 手动表单；预验证；用户保存后创建
- 任务详情：配置编辑 + 历史 result（支持从结果页带 `resultId` 高亮）
- 调度：Cron 自动执行 + 手动触发
- 停止：单任务停止、批量停止
- 导出：result 结果 Excel / CSV

## 相关文档

- 文档总索引：[../../README.md](../../README.md)
- 平台架构：[../../platform/architecture-v1.md](../../platform/architecture-v1.md)
- API 与 DDL：见平台架构文档 §5、§7
- 数据流与职责边界（B 方案）：[../../crawler/data-flow.md](../../crawler/data-flow.md)
- 银行/证券 汇率·手续费（仅爬虫）：[../../crawler/fx-fee-crawl.md](../../crawler/fx-fee-crawl.md)
- 汇率·手续费 P0 实现拆解：[../../crawler/fx-fee-crawl-impl.md](../../crawler/fx-fee-crawl-impl.md)
- 小说榜单爬取 MVP 清单：[../../crawler/mvp-novel-crawl.md](../../crawler/mvp-novel-crawl.md)
