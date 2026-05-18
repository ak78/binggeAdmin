# 小说榜单爬取 — 最小可用（MVP）功能清单

> 目标场景：爬取某平台某频道（或榜单）内前 N 本小说，并将正文下载到本地。  
> 文档版本：v1 · 与当前代码库能力对照编写（执行层仍以单次 GET 为主，本文描述 MVP 应建设范围）。

## 1. 背景与现状

### 1.1 用户目标

一次任务完成：

```text
榜单/频道 URL → 取前 N 本 → 每本元数据 + 章节正文 → 本地 txt（zip 打包下载）
```

### 1.2 当前实现（截至文档编写时）

| 能力 | 配置/UI | 执行 |
|------|---------|------|
| 单 URL HTTP 抓取 | ✅ | ✅ |
| CSS 字段选择器 | ✅ | ✅（仅入口页） |
| pipeline 列表→详情 | ✅ | ❌ |
| follow 跟链 | ✅ | ❌ |
| topN / 分页 | ❌ | ❌ |
| `crawler_result_item` 结构化行 | 表已建 | ❌ 无写入 |
| 按书/章 txt + zip | ❌ | ❌ |
| 无头浏览器 / 登录态 | ❌ | ❌ |

执行核心仍为 `CrawlerEngine`：对 `targetUrl` 发起一次 GET，落盘单个 HTML，并在 `result_preview` 中做字段探测。

### 1.3 MVP 定义

在**静态 HTML、无需登录**前提下，完成可验收的端到端链路；强 JS 渲染站、登录验证码、epub 等明确列为后续版本。

---

## 2. MVP 边界

### 2.1 纳入范围

| 项 | 说明 |
|----|------|
| 入口 | 1 个榜单/频道 URL |
| 规则 | 用户配置 CSS 选择器（可沿用可视化点选） |
| 深度 | 榜单 → 书籍页/目录 → 章节正文（固定三步） |
| 数量 | 任务级 `topN`（如 20，与 `maxFollow` 取 min） |
| 输出 | UTF-8 txt，按目录规则写盘，任务结束打 zip |
| 下载 | HTTP API + 管理端「下载全部」 |
| 礼貌爬取 | `requestIntervalMs` 串行请求 |
| 可观测 | 进度百分比、失败列表、结构化结果行 |

### 2.2 明确不做（后续版本）

- 多频道批量、增量更新、定时 diff
- Playwright / Puppeteer（强 JS SPA）
- 登录、验证码、Cookie 池、代理池
- AI 自动识别站点结构
- epub、PDF、图片附件
- `embedding` 向量检索
- 分布式爬虫、断点续爬（完整版；轻量重试可放 P1）

### 2.3 前提假设

- 目标页服务端直出 HTML，链接为可解析的 `<a href>` 等。
- robots / 版权 / 平台 ToS 由运营在使用前自行确认。

---

## 3. P0 必做功能

### 3.1 任务规则扩展（`crawlRules`）

在现有 `pipeline` 模型上增加**执行语义**，建议契约如下。

```json
{
  "mode": "pipeline",
  "topN": 20,
  "requestIntervalMs": 800,
  "steps": [
    {
      "name": "榜单页",
      "selectors": {
        "bookLink": "a.book-item",
        "bookTitle": ".title"
      },
      "follow": {
        "enabled": true,
        "linkSelector": "a.book-item",
        "linkAttr": "href",
        "maxFollow": 20
      }
    },
    {
      "name": "书籍页",
      "selectors": {
        "title": "h1",
        "author": ".author",
        "chapterLink": "a.chapter"
      },
      "follow": {
        "enabled": true,
        "linkSelector": "a.chapter",
        "linkAttr": "href",
        "maxFollow": 500
      }
    },
    {
      "name": "章节页",
      "selectors": {
        "chapterTitle": "h2",
        "content": "#content"
      }
    }
  ],
  "output": {
    "format": "txt",
    "packZip": true,
    "fileNamePattern": "{bookTitle}/{chapterIndex:03d}_{chapterTitle}.txt"
  }
}
```

| 字段 | 说明 |
|------|------|
| `topN` | 榜单只取前 N 个书籍链接 |
| `requestIntervalMs` | 每次 HTTP 请求间隔（毫秒） |
| `steps[0..2]` | 榜单 → 书详情/目录 → 章节正文 |
| `steps[].follow` | 从当前页抽取下一层 URL 列表 |
| `output.format` | MVP 固定 `txt` |
| `output.packZip` | 是否在服务端打包 zip |
| `output.fileNamePattern` | 相对路径模板，支持 `{bookTitle}` `{chapterIndex}` `{chapterTitle}` 等 |

**兼容**：`mode: single` 时仍走现有单页逻辑；`mode: pipeline` 且含三步时走新执行器。

### 3.2 执行引擎（`PipelineCrawlExecutor`）

新建执行器（或扩展 `CrawlerEngine` 分支），由 `ResultOrchestrator.runOnce` 调用。

```text
入口 URL（榜单）
  → 解析书籍链接列表，截断 min(topN, maxFollow)
  → 对每本书：GET 书籍页 → 解析章节链接列表
  → 对每章：GET 章节页 → 提取 chapterTitle + content（纯文本）
  → 写 txt 文件 + INSERT crawler_result_item
  → 更新 progress_pct
  → 全部完成后打 zip，写入 result_path
```

| 能力 | 要求 |
|------|------|
| 相对 URL | 基于当前页 URL 将 `href` 转为绝对地址 |
| 去重 | 同书、同章 URL 去重 |
| 失败策略 | 单章失败记录原因，默认不中断整任务 |
| 进度 | `progress_pct = 已完成章节数 / 总章节数 * 100` |
| 并发 | MVP **串行**（依赖 `requestIntervalMs`） |
| 请求头 | 复用现有 `requestHeaders` / `authToken` |

### 3.3 结构化落库（`crawler_result_item`）

每章一行，`row_data` 建议结构：

```json
{
  "bookIndex": 1,
  "bookTitle": "书名",
  "author": "作者",
  "chapterIndex": 3,
  "chapterTitle": "第三章",
  "chapterUrl": "https://example.com/ch/3",
  "contentLength": 4521,
  "filePath": "results/123/书名/003_第三章.txt",
  "status": "SUCCESS"
}
```

`crawler_job_result.result_preview` 仅存摘要，例如：

```json
{
  "bookCount": 20,
  "chapterCount": 380,
  "successCount": 375,
  "failedCount": 5,
  "failures": [
    { "url": "https://...", "reason": "HTTP 404" }
  ],
  "sampleBooks": ["书名A", "书名B"]
}
```

### 3.4 文件输出与下载

| 项 | 说明 |
|----|------|
| 存储根路径 | `bingge.admin.modules.crawler.result-storage-path`（已有配置） |
| 目录结构 | `{storage}/{resultId}/{书名}/001_第一章.txt` |
| 编码 | UTF-8；可选从 HTML `meta charset` 探测 |
| 打包 | 任务成功后生成 `{resultId}.zip` |
| API | `GET /api/modules/crawler/tasks/results/{id}/download` → `application/zip` |
| 前端 | 任务结果详情页增加「下载全部（zip）」 |

正文写入前应对 HTML 做文本提取（如 Jsoup `text()` 或保留段落换行），**不得**直接落盘整页 HTML。

### 3.5 前端配置（最小改动）

在 `VisualCrawlRulesEditor` / 任务表单上增加：

| 控件 | 说明 |
|------|------|
| Top N | 数字输入，默认 10，上限建议 50 |
| 请求间隔 | 毫秒，默认 800 |
| 三步模板 | 榜单 / 书籍 / 章节固定标签，章节步含 `chapterTitle`、`content` |
| 打包 zip | 开关，对应 `output.packZip` |

预览与点选：MVP 阶段验证**榜单页**与**章节页**选择器即可。

### 3.6 执行与可观测

- 触发方式：沿用现有手动「执行」与 Cron（`ResultOrchestrator`）。
- 运行中：`RUNNING` + 进度条 + 文案「已爬 x / y 章」。
- 结束后：结果列表可查看摘要；详情页展示 `crawler_result_item` 表格。
- 导出：CSV/XLSX 从 `crawler_result_item` 生成（替代仅元数据单行）。

---

## 4. P1（MVP 后 1～2 周，强烈建议）

| 功能 | 说明 |
|------|------|
| 榜单分页 | `pagination.nextSelector`，翻页直到凑满 `topN` |
| 每书章节上限 | `maxChaptersPerBook`，便于试跑 |
| Cookie / Referer | 写入 `requestHeaders`，满足部分防盗链 |
| 重试失败项 | 对同一 `result_id` 仅重跑 `status=FAILED` 的行 |
| 任务模板 | 预设「榜单→书→章」三步，减少手工配置 |
| 编码探测 | GBK 等 legacy 页面 |

---

## 5. 验收标准

使用**公开静态 HTML 测试页**或内网 mock（含 5+ 书籍链接、每书 2+ 章节）：

1. 配置榜单 URL、`bookLink` 选择器，`topN = 3`。
2. 点击执行，观察 `progress_pct` 从 0% 增至 100%。
3. 结果详情存在 **3 本书 × 每书至少 1 章** 的 `crawler_result_item` 记录。
4. 点击「下载 zip」，解压后目录类似：

   ```text
   书名A/
     001_第一章.txt
     002_第二章.txt
   书名B/
     ...
   ```

5. txt 内容为章节标题 + 正文纯文本（非整页 HTML）。
6. 故意配置错误章节 URL 时：任务状态仍为 **SUCCESS**，`failedCount >= 1`，失败 URL 可在摘要中查看。

---

## 6. 实现顺序（建议迭代）

```mermaid
flowchart LR
  A["① crawlRules 契约"] --> B["② Pipeline 执行器"]
  B --> C["③ result_item + 进度"]
  C --> D["④ txt + zip"]
  D --> E["⑤ 前端 + 联调"]
```

| 迭代 | 交付物 | 粗估人天 |
|------|--------|----------|
| ① | `topN`、`output`、三步 `steps` 解析；`UrlResolver` 工具类 | 1～2 |
| ② | 榜单→书→章串行抓取；间隔与失败跳过 | 3～5 |
| ③ | `CrawlerResultItemRepository` 批量 INSERT；`progress_pct` 更新 | 1～2 |
| ④ | txt 写盘；zip 打包；download API | 2～3 |
| ⑤ | 前端 TopN/间隔/下载；联调与验收用例 | 2～3 |

**合计约 9～15 人天**（1 名熟悉本模块的后端为主，不含目标站逆向）。

---

## 7. 与现有代码映射

| 已有组件 | MVP 用法 |
|----------|----------|
| `ResultOrchestrator` | `runOnce` 内根据 `crawlRules.mode` 分发到 `PipelineCrawlExecutor` |
| `CrawlerEngine` | 保留单页路径；或抽公共 `CrawlerHttpHelper` |
| `CrawlerRuleProbe` | 抽取选择器匹配逻辑供执行器复用 |
| `crawler_result_item` | 正式写入，不再空置 |
| `VisualCrawlRulesEditor` | 扩展 `topN`、`requestIntervalMs`、`output` |
| `ResultExportService` | 新增 zip 流式下载 |
| `EmbedPreviewSanitizer` / 点选 | 仅配置阶段，不进执行路径 |

---

## 8. 上线前站点确认清单

在对接第一个真实平台前，确认：

1. **榜单页**：链接是否为静态 `href`？（若为 JS 渲染，MVP 不支持）
2. **章节列表**：一书一页目录，还是每章独立 URL？
3. **正文容器**：单一 `#content`，还是多段 `p` 拼接？
4. **反爬**：是否必须 Cookie / Referer？（若是，纳入 P1）
5. **合规**：版权与平台协议是否允许批量下载与本地存储

---

## 9. 相关文档

- 数据流与职责边界（B 方案）：[data-flow.md](./data-flow.md)
- 爬虫模块说明：[../modules/crawler/README.md](../modules/crawler/README.md)
- 平台架构（表结构、API）：[../platform/architecture-v1.md](../platform/architecture-v1.md)
