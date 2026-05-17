# 新模块接入清单

在 binggeAdmin 中新增业务模块 `{name}` 时，按下列步骤执行。

## 后端

1. 新建 Maven 模块 `bingge-admin-module-{name}`，父工程 `bingge-admin` 的 `<modules>` 中注册。
2. 包名：`com.bingge.admin.module.{name}`，仅依赖 `bingge-admin-platform`。
3. 在 platform 的 `BinggeAdminApplication` 扫描范围 `com.bingge.admin` 内，确保组件可被加载。
4. Controller 统一前缀：`/api/modules/{name}/`。
5. Flyway：`src/main/resources/db/migration/{name}/V1__init.sql`，使用 schema `{name}`。
6. 配置：`bingge.admin.modules.{name}.enabled=true`。
7. OpenAPI：`@Tag(name = "{模块中文名}")`。

## 前端

1. `src/api/modules/{name}/`
2. `src/views/modules/{name}/`
3. `src/router/modules/{name}.ts`，并在 `router/index.ts` 注册。
4. `src/types/modules/{name}.d.ts`
5. 侧边栏一级菜单 `meta.title` 为模块中文名。

## 文档

1. `docs/modules/{name}/README.md`
2. `docs/modules/{name}/api.md`
3. `docs/modules/{name}/database.md`（若有独立表）

## 禁止事项

- 模块间数据库外键。
- 在 platform 包内编写具体业务逻辑。
- 业务页面放在 `views/` 根目录（应放在 `views/modules/`）。
