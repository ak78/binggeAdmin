# 爬虫模块（crawler）

binggeAdmin 首个业务模块，提供 AI 辅助配置的网页爬虫管理能力。

## 功能范围

- 任务列表：分页、筛选、展示最新 result 状态与进度
- 任务结果：全局 result 流水线视图
- 新增任务：可选 Qwen AI 填表 + 手动表单；预验证；用户保存后创建
- 任务详情：配置编辑 + 历史 result（支持从结果页带 `resultId` 高亮）
- 调度：Cron 自动执行 + 手动触发
- 停止：单任务停止、批量停止
- 导出：result 结果 Excel / CSV

## 相关文档

- 平台架构：[../../platform/architecture-v1.md](../../platform/architecture-v1.md)
- API 与 DDL：见平台架构文档 §5、§7
