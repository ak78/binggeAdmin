# binggeAdmin

个人后台管理系统。平台壳 + 可插拔业务模块架构。

## 技术栈

| 端 | 技术 |
|----|------|
| 后端 | Java 17 · Spring Boot 3.3.4 · Maven · PostgreSQL · Flyway |
| 前端 | Vue 3 · Vite · TypeScript · Element Plus |

## 目录结构

```
binggeAdmin/
├── backend/
│   ├── bingge-admin-platform/       # 平台核心（启动类、R<T>、Flyway、调度 Bean）
│   ├── bingge-admin-module-crawler/ # 爬虫模块（P0 占位）
│   └── bingge-admin-start/          # 可运行装配模块（打包入口）
├── frontend/bingge-admin-web/       # 前端 SPA
└── docs/                            # 架构与模块文档（入口见 docs/README.md）
```

## 快速开始

### 1. 数据库

```bash
createdb bingge_admin
# 或使用 psql 创建数据库 bingge_admin
```

修改 `backend/bingge-admin-platform/src/main/resources/application.yml` 中的数据源账号密码。

### 2. 配置 AI（可选）

```bash
export DASHSCOPE_API_KEY=你的通义千问_API_Key
```

### 3. 启动后端

```bash
cd backend
mvn clean package -DskipTests
java -jar bingge-admin-start/target/bingge-admin-start-1.0.0-SNAPSHOT.jar
```

开发模式：

```bash
cd backend/bingge-admin-start
mvn spring-boot:run -Dspring-boot.run.profiles=dev
```

- 健康检查：<http://localhost:8080/api/platform/health>
- 爬虫模块：<http://localhost:8080/api/modules/crawler/health>
- Swagger：<http://localhost:8080/swagger-ui.html>

### 4. 启动前端

```bash
cd frontend/bingge-admin-web
npm install
npm run dev
```

访问 <http://localhost:5173>，首页可检测平台与爬虫模块连通性。

## 文档

- [架构 V1](docs/platform/architecture-v1.md)
- [新模块接入](docs/platform/adding-new-module.md)

## 实施阶段

| 阶段 | 状态 |
|------|------|
| P0 平台壳 | ✅ |
| P1 爬虫业务 | ✅ CRUD + 四页 |
| P2 调度与执行 | ✅ Cron 调度、执行流水线、停止/批量停止、手动触发 |
| P3 增强 | ✅ 预验证、导出、AI 填表（Qwen） |
