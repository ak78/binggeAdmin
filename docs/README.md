# binggeAdmin 文档索引

本目录存放平台与业务模块的设计、架构及场景规划文档。代码实现以仓库内源码为准；标注 **「后期实现」** 的文档仅为需求记录，尚未全部落地。

---

## 快速导航

| 我想… | 去看 |
|--------|------|
| 克隆仓库后如何启动 | [../README.md](../README.md) |
| 了解整体架构、表结构、API 约定 | [platform/architecture-v1.md](./platform/architecture-v1.md) |
| 新增一个业务模块 | [platform/adding-new-module.md](./platform/adding-new-module.md) |
| 了解爬虫模块已有功能 | [modules/crawler/README.md](./modules/crawler/README.md) |
| 确认爬虫是否应写业务表 | [crawler/data-flow.md](./crawler/data-flow.md) |
| 规划汇率/手续费抓取 | [crawler/fx-fee-crawl.md](./crawler/fx-fee-crawl.md) |
| 准备开发汇率爬虫 P0 | [crawler/fx-fee-crawl-impl.md](./crawler/fx-fee-crawl-impl.md) |
| 规划小说榜单下载 | [crawler/mvp-novel-crawl.md](./crawler/mvp-novel-crawl.md) |

---

## 目录结构

```text
docs/
├── README.md                 # 本文件：文档总索引
├── platform/                 # 平台级（跨模块）
│   ├── architecture-v1.md
│   └── adding-new-module.md
├── modules/                  # 各业务模块说明
│   └── crawler/
│       └── README.md
└── crawler/                  # 爬虫场景与专项设计
    ├── data-flow.md
    ├── fx-fee-crawl.md
    ├── fx-fee-crawl-impl.md
    └── mvp-novel-crawl.md
```

---

## 根目录

| 文档 | 说明 |
|------|------|
| [../README.md](../README.md) | 项目总览：技术栈、目录结构、数据库与前后端启动步骤 |

---

## platform/ — 平台级

| 文档 | 说明 | 状态 |
|------|------|------|
| [architecture-v1.md](./platform/architecture-v1.md) | **主架构文档 V1**：定位、技术栈、Maven 模块、API 规范、爬虫路由/页面、数据库 ER/DDL、调度与执行、AI、风控等 | 已维护 |
| [adding-new-module.md](./platform/adding-new-module.md) | **新模块接入清单**：后端/前端/文档步骤与禁止事项 | 已维护 |

### 架构文档中提及、尚未单独成文的文件

以下在 `architecture-v1.md` §3 仓库结构中有占位，**当前仓库未创建**，相关内容仍以架构正文为准：

| 计划路径 | 预期内容 |
|----------|----------|
| `platform/tech-stack.md` | 依赖版本清单（可选） |
| `modules/crawler/api.md` | 爬虫 API 明细（可选，现见架构 §5） |
| `modules/crawler/database.md` | 爬虫 DDL/ER 摘要（可选，现见架构 §7） |

---

## modules/ — 业务模块

按模块分子目录，每个模块至少一份 `README.md`。

| 路径 | 说明 | 状态 |
|------|------|------|
| [modules/crawler/README.md](./modules/crawler/README.md) | 爬虫模块：已实现功能、B 方案原则、场景文档入口 | 已维护 |

---

## crawler/ — 爬虫场景与约定

与 `modules/crawler/README.md` 配合：**模块 README** 偏现状与索引；**本目录** 偏场景需求、数据流约定与分期规划。

| 文档 | 说明 | 状态 |
|------|------|------|
| [data-flow.md](./crawler/data-flow.md) | **数据流总则（B 方案）**：爬虫只写 `crawler_job_result` / `crawler_result_item`；业务指定表由独立同步实现 | 架构已采纳 |
| [fx-fee-crawl.md](./crawler/fx-fee-crawl.md) | 银行/证券 **汇率·手续费**：需求范围、`row_data`（`fx-fee-v1`）契约；不写业务表 | 仅文档，后期实现 |
| [fx-fee-crawl-impl.md](./crawler/fx-fee-crawl-impl.md) | 上项 **P0 实现拆解**（迭代、类清单、验收） | 仅文档，后期实现 |
| [mvp-novel-crawl.md](./crawler/mvp-novel-crawl.md) | **小说榜单**爬取 MVP：Top N、章节、txt/zip | 仅文档，后期实现 |

### 场景文档关系

```text
data-flow.md（所有场景共通：只落爬虫结果）
    ├── fx-fee-crawl.md ──► fx-fee-crawl-impl.md（汇率/手续费）
    └── mvp-novel-crawl.md（小说下载）
```

**业务表同步**（汇率写入指定表等）：独立需求，不在上述爬虫文档实现范围内；见 [data-flow.md](./crawler/data-flow.md) §2。

---

## 推荐阅读顺序

### 新成员 onboarding

1. [../README.md](../README.md) — 跑通环境  
2. [platform/architecture-v1.md](./platform/architecture-v1.md) — 建立全局图景  
3. [modules/crawler/README.md](./modules/crawler/README.md) — 当前唯一业务模块  

### 扩展平台

1. [platform/adding-new-module.md](./platform/adding-new-module.md)  
2. 在 `docs/modules/{name}/` 下新增模块 README  

### 迭代爬虫能力

1. [crawler/data-flow.md](./crawler/data-flow.md) — 先确认落库边界  
2. 按场景阅读 `fx-fee-crawl.md` 或 `mvp-novel-crawl.md`  
3. 开发前再看对应 impl / MVP 拆解文档  

---

## 文档维护约定

| 约定 | 说明 |
|------|------|
| 平台级变更 | 更新 `platform/architecture-v1.md`，必要时同步本索引 |
| 新模块 | 新增 `docs/modules/{name}/README.md`，并在本文件「modules」一节登记 |
| 新场景（爬虫） | 在 `docs/crawler/` 增加独立 md，于 `modules/crawler/README.md` 与本文登记 |
| 规划未实现 | 文首注明 **「仅文档规划，后期实现」**，避免与代码能力混淆 |
| API/DDL 拆分 | 若从架构正文拆出 `api.md` / `database.md`，在本索引「尚未单独成文」表中改为已维护 |

---

## 变更记录

| 日期 | 说明 |
|------|------|
| 2026-05-17 | 初版：汇总现有 7 篇文档与索引结构 |
