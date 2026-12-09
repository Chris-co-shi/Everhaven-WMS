# Web 基础工程实施记录

[实施任务书](EverHaven-WMS-Web-Implementation-Report.md)

## 阶段 0 · 工程约束与基线

- 基于 Everhaven-WMS `f50d2a3` 核对工作区。任务书已有用户暂存与未暂存变更。新增 `web/AGENTS.md`，增量补充 `server/AGENTS.md`。本阶段只修改文档。
- Web 基线为 Node 25.9.0、pnpm 10.33.0，冻结锁文件解析 Vue 3.5.46、Vue Router 4.6.5、Pinia 4.1.0、Vite 8.4.0、Axios 1.22.0、Vue I18n 11.4.27、Reka UI 2.12.0。应用 TS 继承 `strict: true`，已开启 `noUncheckedIndexedAccess`。依赖已有 Vitest、Vue Test Utils，仓库尚无 Web 测试脚本与测试文件。
- `pnpm install --frozen-lockfile`、`pnpm lint`、`pnpm type-check`、`pnpm build-only` 通过。原有 `pnpm format:check` 仅报告实施任务书格式问题。
- Server 使用 JDK 25.0.1、Maven 3.9.0、Spring Boot 4.1.3、Framework 本地 `0.0.1-SNAPSHOT`。空白隔离 PostgreSQL 18.4 顺序执行了仓库现有的 13 个 SQL。首次启用集成测试时，应用拒绝空数据库密码。改用非空测试凭据后，`JDK_JAVAC_OPTIONS=-proc:full mvn -B -ntp -f server/pom.xml -Dmaven.compiler.fork=true package` 通过，35 项测试全通过，含 27 项认证集成测试。
- 已知现状包括显式认证路由、Access Token 存于 sessionStorage、Refresh Token 仅内存、管理页本地分页和静态文案。分别按任务书安排在后续阶段处理。Framework SNAPSHOT 与源码的一致性留待对应集成阶段核验。
- 用 npm 官方源执行 `pnpm audit --prod --registry=https://registry.npmjs.org --audit-level high`，生产依赖无公告。全量审计报告 ESLint 开发链的 `cross-spawn` 有高危和严重公告。该链仅用于开发校验，需在生产交付阶段继续核对修复版本与受影响场景。
- **验收通过。** 阶段 1 迁移 App、Pages、Shared，固定 Node/pnpm，加入 Steiger 与 Vue Query 装配，验证真实页面、架构依赖正反例与静态门禁。

## 阶段 1 · FSD 与技术基线

- 迁移现有源码到 `src/app`、`src/pages`、`src/shared`。国际化管理两条路由共享一个 Slice，沿用现有语言接口、列表逻辑与样式。路由经 Slice Public API 懒加载。Vue Query 5.108.7 在 App 装配，默认关闭自动查询重试。业务请求与服务端契约沿用原实现。
- 以 `.node-version` 和 `packageManager` 固定 Node 24.24.0、pnpm 10.33.0。保留严格 TypeScript 检查。`pnpm check` 汇总静态质量检查，`pnpm build` 只构建产物。Prettier 对已有实施任务书做单文件排除，保留用户原排版。
- `pnpm install --frozen-lockfile`、`pnpm check`、`pnpm build` 通过。Steiger 0.10.0 和 FSD 插件 0.8.2 实测允许合法导入，拒绝反向依赖、同层跨 Slice、绕开 Public API 的 TypeScript 导入。现有 ESLint 对 Steiger 漏检的别名深层 Vue 导入补充拦截，静态和动态反例均失败。现有源码导入图核对 116 个文件、191 条内部边，未发现循环。
- 实际 Chrome 158 连接 Spring Boot 和独立隔离 PostgreSQL，迁移前后均通过受保护路由登录回跳、有效会话刷新页面、语言新建与删除、消息列表读取、中英文和明暗切换、Esc 关闭弹窗与焦点恢复。使用独立测试语言标签，避免已有软删除记录占用标签。1366×768 与 960×720 共六张截图逐文件比对一致，证据位于本地忽略目录 `web/test-results/web-foundation-stage1/`。
- 生产依赖审计无公告。Steiger 的间接依赖 `tsconfck` 声明支持 TypeScript 5，本仓库的 TypeScript 6.0.3 上已实测架构正反例。安装提示跳过可选的 `vue-demi` 安装脚本，当前 Vue 3 构建与浏览器验证通过。阶段 0 的开发依赖审计发现仍待处理。
- **验收通过。** 阶段 2 的前置条件已具备，实际接口契约和生成类型在该阶段验证。
