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

## 阶段 2 · 前后端公共契约

- 从 `3f4ff24` 接续。复用 Framework `Result`、`PageQuery`、`PageResult` 的现有接口，保留 HTTP 200 业务拒绝及既有 HTTP 错误状态。语言与消息管理表格采用服务端分页，Web 使用生成类型关联方法、路径、请求和响应。
- 复用本机隔离 PostgreSQL 18.4 实例，新建空白测试库并顺序执行现有 13 个 SQL。通过 `WebContractTest` 的两项测试导出 OpenAPI 3.1，并以 `pnpm api:check-live` 校验 16 组真实 HTTP 样本、快照与生成类型。样本覆盖分页顺序与上限、超出 JS 安全整数的 Snowflake ID 和版本、可空字段、带偏移的时间点、字段错误、版本冲突、401/403 和 Request ID。纯日期和 Decimal 使用真实接口中的文本往返及序列化验证，库存数量的字段约束与舍入留待业务开发。
- 两个 Node 契约脚本因缺少显式导入触发 ESLint `no-undef`，补齐 `node:process` 和 `node:url` 导入后，`pnpm api:check-live` 和 `pnpm check` 通过。此前 `pnpm build` 已通过，脚本修改不影响构建输入。隔离库上的 Maven 回归另有 35 项通过，含 27 项认证集成测试。
- GitHub 已识别契约 Workflow，`actionlint` 通过。oasdiff 1.42.0 对同一快照返回成功，删除 `POST /i18n/locales/page` 的反例返回失败。远端尚无该 Workflow 的运行记录。本机 GitHub 凭据缺少 `read:packages`，包查询返回 403，因此 GitHub Runner 的 `GITHUB_TOKEN` 能否跨仓库读取 Framework SNAPSHOT 尚待实跑确认。
- **阶段 2 本地验收通过。** 契约导出依赖 `ContractDescription.java` 对 Springdoc 的手工修正，新增或修改 DTO、路由及异常时需同步用真实报文验证。字段错误与 TanStack Form 的集成留待阶段 5，认证生命周期改造留待阶段 3。

## 阶段 3 · 认证、RBAC 与动态菜单

- 从 `b6a9a3e` 接续。菜单迁入 Auth 的 Controller、DTO、Entity、Error、Repository、Service 分层。JPA Repository 管理读写，`@SnowflakeId` 生成主键，`@Version` 配合客户端版本校验与统一冲突处理。更新通过受管实体的 Dirty Checking 落库，flush 后返回实际版本。字段没有变化时返回原版本。结构写入在读树之前取得 PostgreSQL 事务表锁，保留原路由、表名、权限及菜单规则。创建与更新审计复用 `JpaAuditConfig`。
- `V20261210_01` 保留，审计列补齐集中在 `V20261210_02`。在两个隔离 PostgreSQL 18.4 库从历史脚本升级，审计增量均保留 5 条菜单和预先修改过的排序，存量审计填入 `SYSTEM` 与迁移时间。部署顺序和回退方式见[安全运维说明](../../../server/docs/security-operations.md)。
- 认证就绪后访问登录页会按静态路由名回跳，非法目标回系统页。更新 OpenAPI 3.1 快照及 TypeScript 类型。Maven `LocalAuthIntegrationTest` 30 项、`WebContractTest` 2 项全部通过，含 CSRF、撤销、Cookie 轮换和版本冲突。首次运行发现原认证测试切片缺少 I18n Repository 装配，补齐后通过。`pnpm api:check-live` 验证 28 组真实 HTTP 报文，`pnpm check` 和 `pnpm build` 通过。
- Chrome 158 通过本机 HTTPS 代理连接真实后端和隔离库。验证直接访问与登录回跳、页面刷新、Token 续期、跨标签页串行轮换、过期 Token 退出、账号切换、撤权 403、动态菜单显隐及维护。实际并发互挂两分组时仅一边成功，另一边被拒绝。确认旧 Bearer 被拒绝、等待续期的旧请求未发出、延迟旧响应未恢复旧身份，以及服务端已轮换但响应丢失时，跨标签页和重载没有重试，重新登录可恢复。仅日志保存在本机忽略目录 `web/test-results/web-foundation-stage3/`。
- **阶段 3 本地验收通过（100%）。** 验收覆盖本机 Chrome 环境。正式部署需按顺序先执行 SQL；远端 CI 权限沿用阶段 2 的未决记录。

## 阶段 4 · 国际化运行时与偏好

- 从阶段 3 提交 `b02569c` 开始。Framework 负责一致性快照、实际语言、候选回退和 Bundle 原始模板。WMS 提供公开语言目录与白名单 Bootstrap、认证 Bundle、进程内两分钟缓存和 ETag。消息事务使用已有的提交后事件，语言目录使用事务监听器。语言层级和默认语言共用回退链，因此提交后整体替换缓存，旧读取仅能写回旧缓存。
- Preferences 独立维护系统默认与当前用户覆盖。字段为空时继承，个人重置保留版本行。语言目录默认语言是 Framework 的消息回退基线，系统偏好可以独立选择启用语言作为默认界面语言。登录前语言及主题属于本机启动项，登录后优先使用服务器有效配置，工作区快捷切换仅在当前会话生效。
- 增量脚本 `V20261210_03` 需要先完成 `V20261210_02`。在 PostgreSQL 18.4 隔离库顺序执行历史 SQL 与本阶段脚本成功。正式升级前停止旧版本写入并备份，使用遇错停止的 SQL 客户端执行脚本（内含事务）。执行中失败回滚，提交后需撤回时停写并从升级前备份恢复。
- 隔离 PostgreSQL 18.4 上用带既有账号、自定义译文和停用消息的阶段 3 基线升级，再改动系统主题、停用菜单、撤销权限后重跑。账号、译文、停用状态、主题和撤权结果均保留。生产发布仍须按上述顺序执行。
- `JDK_JAVAC_OPTIONS=-proc:full mvn -B -ntp -f server/pom.xml -Dmaven.compiler.fork=true package` 通过，40 项测试通过，含 30 项认证集成测试。真实 HTTP 覆盖公开范围、认证拒绝、第三语言及停用后的回退、旧库空白译文、提交失效、回滚后 ETag 保持、304、偏好继承、重置、版本冲突和字段错误。OpenAPI 及 TypeScript 由实际后端导出生成，`pnpm api:check-live` 通过 50 组实际 HTTP 样本。Node 24.24.0 下 `pnpm check` 和 `pnpm build` 通过。
- Chrome 158 经本地 HTTPS 接真实后端及隔离库。验证登录前语言和主题、错误密码反馈、真实三种语言与位置占位符、特殊字符纯文本渲染、延时旧请求隔离、译文维护后无需重建、个人设置跨浏览器恢复、临时覆盖保留、账号隔离、退出撤销和 403、资源及偏好加载失败后重试。浏览器还验证上海时区跨日及高精度十进制展示。验证摘要保存在本地忽略目录 `web/test-results/web-foundation-stage4/`。
- **阶段 4 本地验收通过。** 运行时缓存为进程内缓存，直改数据库或其他实例修改由两分钟 TTL 与页面重新激活后的重新验证接续。日期、时间和数字提供公共格式化能力。界面密度已存储并写入运行态，完整密度视觉体系属于阶段 5。

## 阶段 5 · 设计系统与业务组件

- 已实现 EverHaven 原始、语义、组件三层 Token，现有 Theme 与 Preferences 驱动样式和分页。分类目录首次接入 Vxe Table 开源核心、TanStack Form、Zod、远程 ReferenceSelect。开发模式可在分类路径加 `?gridCheck=1` 验证编辑表格与 Decimal String，数据只留在当前表单。
- 分类服务扩展了 JPA 后端分页、字面关键词、白名单排序及 ID 次序。写入复用已有权限、乐观锁和结构化字段错误。分类 Web 删除带读取版本，旧客户端可省略。新增 `V20261210_05` 提供双语资源和菜单，可在已应用阶段 4 的 PostgreSQL 上执行，保留原有翻译及菜单配置。
- 初轮 Maven 40 项测试、54 组实际 HTTP 契约、`pnpm check` 和 `pnpm build` 通过。Chrome 已观察浅色分类表格，并操作服务端筛选、排序、分页、引用翻页、表单字段错误及草稿保留。初轮浏览器检查发现菜单注册漏项和草稿键盘焦点需复核。

### 阶段 5 · 合并后的本地验收

- 从 `648e96c` 接续，远端契约 #5 重跑在此基线上成功：WebContractTest 2 项、54 组实际 HTTP、TypeScript 检查；手动 dispatch 未执行 PR oasdiff。
- 新增 `V20261210_06` 对分类编码建立数据库唯一约束。应用层查重及统一持久化冲突处理保留；升级前停写并检查重复编码，重复时停止升级，由业务确认清理方案。脚本为单条事务性 DO 语句，可在隔离库按顺序验证；回退需停写并按变更审批移除新增约束或恢复升级前备份。
- DecimalDraft 显式区分合法 Decimal String 与含原文和输入语言的非法草稿。Zod 提交校验拒绝非法草稿并输出字符串；数量组件同步该草稿契约。新增本地化分组、精度、空值及临时输入回归测试。
- 编辑表格等待单元格真实挂载后聚焦，处理行索引变化及 Enter 输入法边界；ReferenceSelect 补充禁用、无效选择、详情 ID 不一致和销毁后的响应隔离。后续实测见下。
- 2026-12-10 同步远端 `main`，验收基准为 `cd626cb3e4f16ccec906b266dcad621cd4ac246247588eb3d40f8c4dc77fb9c8`，工作区起始干净。[PR #2 CI](https://github.com/Chris-co-shi/Everhaven-WMS/actions/runs/48549997596) 的 `ca1512e` 与合并提交文件树一致，复用 PostgreSQL 初始化、2 项 WebContractTest、54 组真实 HTTP、3 项 Vitest、前端检查与构建、oasdiff 结果。本地仅重新打包以启动验收后端，并对本地修复执行前端门禁。
- PostgreSQL 18.4 另建仅监听回环地址的实例，顺序执行 18 个历史脚本。重复编码使 `V20261210_06` 以 SQLSTATE `23505` 失败，整表快照一致，约束未创建。隔离数据纠正编码后，升级及重跑均保留记录的 ID、编码、名称和版本，且只建立一个约束。临时数据库触发器让两笔实际 HTTP 写入均走到数据库写入边界。并发同码创建及两条分类并发改为同码均为一笔成功、一笔 HTTP 200 `DATA_DUPLICATE_KEY`，最终各只有一条目标记录，失败的改码保留原编码。
- Chrome 158 接真实 Spring Boot 和隔离库。分类动态菜单、创建、编辑、删除、服务端分页/筛选/键盘排序、末页修正、字段错误聚焦、版本冲突及丢失写入响应时保留草稿均通过。保存请求延迟期间重复提交只发出一次写入。普通已登录账号可读目录，写入控件隐藏，写请求返回 403。切换账号时释放旧响应未恢复原选择。
- DecimalInput 和 QuantityInput 在真实 Chrome 的 TanStack Form 临时验证页覆盖中、英、德、法、印度分组与阿拉伯数字，以及空值、零、负数、精度、范围、真实剪贴板非法分组、未完成输入、编辑中切换语言、聚焦时重置/回填、本地保存拒绝后保留草稿。合法值按 Decimal String 传递。原有 `?gridCheck=1` 验证新增聚焦、Enter/Shift+Enter/Tab、Chrome CDP 中文组合输入及组合态 Enter、删除中间错误行、字段索引和无损提交。
- ReferenceSelect 通过真实分类 API 验证防抖、分页、鼠标与键盘选择、Esc 后焦点、跨页选择及详情回显、慢响应隔离、搜索和详情失败重试。禁用、父级与会话上下文变化、销毁和忽略取消的迟到响应使用同一真实 API 在浏览器组件验证页覆盖。分类领域目前没有停用状态，QuantityInput 目前没有正式库存写入入口，两项均待相应业务切片联测。
- 发现并修复两项缺陷。Reka 在回传选项前关闭弹层，触发选项清理，导致鼠标或 Enter 选不中。改为在选项的 `select` 事件消费记录并关闭弹层。分类操作按钮的外侧焦点环被 Vxe 单元格裁掉，改用焦点环 Token 在按钮内侧绘制，保留数据列的长文案提示和表格密度。
- Chrome 实查 1366×768 / 100% 的浅色标准密度英文、1280×720 / 125% 的深色紧凑中文、1920×1080 / 150% 的 System 模式与明暗系统切换。抽查分类、设置和译文页、长名称、控件及行高、表格滚动、下拉、弹窗错误定位及 Esc 后的焦点恢复。紧凑分类行高实测 38 CSS px。
- FSD 静态门禁通过。复核范围内继续由 TanStack Form 管理业务草稿，Vxe 开源核心（MIT）负责渲染与导航适配，JPA 受管实体和数据库约束负责写入，统一异常层映射持久化冲突。分类文案从数据库 Bundle 获取，个人设置保存后驱动主题、密度、语言和分页。前端构建仍报告超过 500 kB 的分块警告。
- 本地执行 `JDK_JAVAC_OPTIONS=-proc:full mvn -o -B -ntp -f server/pom.xml -Dmaven.compiler.fork=true -DskipTests package`、JDBC 迁移与并发 HTTP 检查、Chrome 验收脚本，以及 `pnpm check`、`pnpm build` 和 `git diff --check`。证据保存在本地忽略目录 `web/test-results/web-foundation-stage5/final/`，含数据库日志与代表性截图。生产库、生产部署和具体库存单据联调未验证。
- **阶段 5 本地验收通过（100%）。** 结论覆盖合并基准与上述两项本地修复。

## 阶段 6 · 真实业务参考闭环

- 本地基线为 `main` 的 `222d0bf8976d7e8292d9ffb6758d002fbc093635b61d0936246369df4598ecc0`，起始工作区干净。该提交独立收录阶段 5 的引用选择、分类焦点环和最终验收记录。远端仍为 `cd626cb`。
- 语言和消息分页改由 Vue Query 管理，查询键隔离会话和筛选条件，偏好页大小变化回到首页，删除末页记录后修正页码。列表集成 Vxe Table。语言、消息定义和译文编辑使用 TanStack Form、Zod 和结构化字段错误。偏好页暂停版本冲突或结果未知的写入，重新加载失败保留草稿。
- 修复动态菜单编辑器遗漏 `preferences-defaults` 路由选项。修改前在 Chrome 打开系统默认偏好菜单记录时，路由下拉为空。修改后保留绑定，真实保存及入口访问通过。菜单权限与后端路由定义沿用现有规则。
- Chrome 连接真实 Spring Boot 与阶段 5 PostgreSQL 18.4 隔离库的独立副本。实测登录回跳、重载恢复、退出与账号切换。语言创建、筛选、编辑、删除和重复标签错误聚焦通过，写入失败保留草稿。消息列表请求服务端第二页，按个人偏好传递页大小。真实创建消息并写入译文后，浏览器重新请求当前语言 Bundle，拿到已提交译文。译文并发冲突保留草稿并阻止再次提交。只读账号语言页可打开，创建入口隐藏，直接写语言和消息接口返回 403。
- 个人偏好实测冲突、重新读取失败后保留草稿、重新加载后保存、中英文切换和重置。系统默认主题通过菜单入口修改，个人覆盖为空时取得新的有效主题。账号切换后旧偏好和延迟的分类查询响应均未污染新会话。
- 分类复用阶段 5 实现和数据库并发证据，重跑 Chrome 分类 CRUD、服务端分页筛选及键盘排序、引用选择、结构化字段错误聚焦、草稿保留、Decimal String 精度与只读权限。Token 续期、认证与资源加载失败的区分、语言默认及回退机制沿用阶段 3–5 已验收实现和已有证据。
- 更新 [Web 开发说明](../../README.md)，通过分类及译文实现说明 Page Slice、查询键、契约、表单、权限和资源交付。本阶段变更均在 Web，后端、Framework、SQL 和公共契约沿用当前基线。
- 隔离库执行 `WebContractTest`，2 项通过。真实 OpenAPI 快照及生成类型无差异，`pnpm api:check-live` 验证 54 组 HTTP。执行 `pnpm check`、`pnpm build` 和 `git diff --check` 均通过。Node 25.9.0 触发项目 Node 24.24.0 版本范围提示，构建仍有既有的 500 kB 分块提示。
- **阶段 6 本地验收通过。** 证据存于本机忽略目录 `web/test-results/web-foundation-stage6/`。生产库、远端 CI 与部署未验证。库存单据、物料、仓库、库位、库存及其他仓储流程属于后续业务范围。

## 阶段 7 · 生产交付与最终验收（2026-12-10）

- **基线与状态。** 起始工作区干净，本地 `main`、`origin/main` 和远端均为阶段 6 独立提交 `6c106f0f7972f6688bb2068bf988fa2ef2a25e90bbd05bc8ed7cada007954a3f`。阶段 7 变更保留在本地工作区。[任务 WMS-WEB-07](https://app.notion.com/p/432cd4dc1e90812ebc4acc4b1b662e24)
- **构建。** macOS arm64 使用 Oracle JDK 25.0.1+8、Maven 3.9.16、Node 24.24.0、pnpm 10.33.0、PostgreSQL 18.4，类生产入口使用 Nginx 1.28.3。Node 官方 SHA-256 已核对。Spring Boot 4.1.3。父 POM 固定编译与打包插件并启用 Java 25 注解处理。仓库内 Maven 设置声明 GitHub Packages。此次实际使用显式本地 Maven 库中的 Framework 安装构件。包缓存中的远端元数据 `20261210.123208-2` 与本地安装来源不同，本机现有 GitHub CLI 登录读取 Packages 返回 401，旧 Runner 的包访问证据仅适用于旧版本。SNAPSHOT 可变，严格的构件级复现待发布不可变 Framework 版本并重跑集成与契约。
- **CI。** 复用 [web-contract.yml](../../../.github/workflows/web-contract.yml)，覆盖 main 推送、PR 与手动触发，排除纯文档变更。PR 用目标 SHA，main 用推送前 SHA，手动无基线时在摘要标明未比较。核对 Checkout v7.0.1、setup-java v4.9.1、setup-node v4.4.0 固定 SHA。可信任务增加 PostgreSQL 全量 Maven 回归、实际测试零跳过检查、可执行包、生产依赖审计与类生产 E2E。外部 PR 运行无私有包权限的 Web 门禁。Maven 429 最多三次尝试，构件与日志留在临时 Runner。actionlint、Bash 语法检查和本机等效流程通过。oasdiff 1.42.0 以 `HEAD^` OpenAPI 为基线在本机检测到零变更。阶段 7 工作流尚无远端运行，已有成功记录来自此前提交。
- **回归与类生产。** Maven `clean verify` 40 项通过，含 30 项认证集成和 2 项 WebContractTest，0 跳过。冻结安装、Vitest 3 项、`pnpm check`、`pnpm build --manifest` 和 54 组 `pnpm api:check-live` 均通过。`deploy/verify-local.sh` 使用新的隔离库，从生产 dist 和可执行 JAR 经 Nginx HTTPS 跑通 Chrome 158，覆盖匿名深链、登录、重载续期及轮换、退出及撤销、RBAC、分类查询/CRUD/版本冲突草稿、引用选择、译文与 ETag、偏好和语言切换。实际浏览器开发夹具复测 Decimal String 和键盘输入，通过后确认未进入生产包。Safari 27.2 因本机 Remote Automation 未启用而未验证，Edge 未安装。证据位于本机忽略目录 `web/test-results/production-e2e/`。
- **安全与观测。** HTTPS 验证了 Secure、HttpOnly、SameSite=Strict、`/api/auth` Cookie、CSRF 拒绝、同源 CORS、Token no-store、普通账号写入 403 及公开管理端点 404。CSP 只允许本站脚本，内嵌样式供动态布局使用，内嵌字体供 Vxe 图标使用，Zod 使用无动态代码模式。生产包排除固定联调账号 SQL，数据库凭据由环境显式提供。Gitleaks 检查 Git 历史和 dist 未发现命中，代表性运行及构建日志未命中本次验收凭据和 JWT 模式。dist 无 Source Map。回环管理端口实测 readiness UP、构建版本与 HTTP 指标，Request ID 可在应用和代理日志间关联。
- **依赖。** npm 公共注册表审计的生产依赖 0 公告。ESLint 的 `cross-spawn` 从 7.0.6 定向固定到 7.1.1，Windows 开发链的 1 个严重及 2 个高危公告消失。余下 5 中、1 低均来自开发工具的 `glob` 13.0.6 和 `minimatch` 10.2.6/11.0.9，涉及模式、扫描路径及中断，当前生产 dist 和 Linux Runner 的固定检查参数无对应运行入口。后续随上游兼容升级复审，保持输入受控。OSV-Scanner 2.7.1 对 92 个内嵌运行构件与测试 classpath 合计 148 个 Maven 坐标未返回公开公告，私有组件覆盖受公告源限制。Vue、Vxe Table、Reka UI 和 Framework 为 MIT，Spring Boot 与 Playwright 为 Apache-2.0。类生产直接运行 JAR/Nginx/PostgreSQL，未作生产镜像扫描。
- **产物和性能。** 认证就绪后才加载工作区与业务分块。入口 JS 自 520.63 kB / gzip 181.58 kB 降至 493.06 kB / 173.95 kB。Vxe 为主、含 xe-utils、Zod 与 TanStack Form 的表格分块为 628.38 kB / 189.69 kB，仅管理路由按需加载，保留警告阈值。Chrome 回环实测登录首屏 11 项资源、传输约 224 kB，未请求表格。分类暖缓存重载 18 项资源，确认零静态资源网络传输。启动请求、分页与筛选、表格渲染、Bundle 304、SPA 切换取消旧查询均验证。这些数据仅代表本机样本。Nginx 实测旧与新哈希文件可并存、入口重验返回 304、HTTP 308 跳转及缺失 Chunk 404。
- **SQL 和恢复。** [执行清单](../../../server/scripts/apply-sql.sh) 全新初始化 18 条历史脚本，排除本地账号脚本。代表性库从 `V20261210_05` 升级，重复分类触发约束脚本回滚，人工修正后成功。账号、授权、菜单、译文、偏好与主数据保留。PostgreSQL 18.4 `pg_dump -Fc` 与 `pg_restore --single-transaction` 在独立库完成恢复，数据导出比较一致。以单独的非超级用户运行恢复库，验证应用启动、旧管理员登录、权限判断、存量分类读取、新增和删除。
- **校验指纹（SHA-256）。** Framework Core JAR `395f766a8a27c56d9146441683ec86d88d6fb9c439fb2c1b1c371fd02b461bbb`，I18n JAR `49c5b83bb1c586585981be0facd015053685a4b7383c7c80608365fa51f4dfed`，BOM POM `1dd918106a8deb7038a4caef9c00a133c9e961b37dfffaadbd20252fb38e2612`。WMS JAR `a381a76e0f42d9f33788f376c46bf926a089904490f58e8537fdd2ce920752e1`，dist 文件校验清单 `b06ed97de638b8f07130bff6cada99168ae3ed073cbc8090da0e177bb0a2d752`，pnpm lock `da94be977782772baf6f3517ec903f4c92639a2527f3a15fdcf2bef60b0f2482`。
- **验收结论与接续。** 基础工程的本地构建、回归和类生产验收通过。整体交付待获准发布阶段 7 变更后验证远端可信 Runner 及实际包访问，并完成目标浏览器抽查。正式生产环境未部署、未验收。应先确认用户认可基线、CI 和部署风险，再进入真实 WMS 业务需求，运维按 [生产交付与恢复](../../../server/docs/production-delivery.md) 执行。

## WMS UX · U3～U5 本地交付

- **版本。** 本地 `feat/ux-u3-u5-product-experience` 工作区，基线 `c85120e6c112b042285ae2f7af14df86c08813dad792540a3c1dab8c21b7b774`。基线 CI #48742578274 成功。本轮工作区尚无对应远端运行。
- **U3。** 分类、语言、消息列表统一页头及工具栏职责；短关键词防抖并写入路由，Vue Query 按会话及生效条件读取分页，使用实际总数和页数修正末页。分类保留服务端编码／名称排序；语言、消息沿用接口固定顺序。隐藏消息版本，保留写入版本校验。语言排序号按数字偏好格式化。
- **U4。** 保留分类、语言、消息和偏好的草稿及旧版本提交阻断。通过现有接口重读并展示最新值，核对后可手动采纳新版本；断线与未知结果走核查路径。成功使用右上角非阻断反馈。双语增量 `V20261211_03` 使用既有 SQL 发布清单，保留已有译文。
- **U5。** Node 24.24.0、pnpm 10.33.0 的静态检查、6 项 Vitest 与构建通过。Java 25.0.1、Maven 3.9.16 离线使用本机 Framework 构件，43 项测试通过、0 跳过。54 组实际 HTTP 报文与 OpenAPI 快照一致。PostgreSQL 18.4 新库初始化、旧库升级及增量重跑通过，Chrome 158 经 Nginx HTTPS 完成生产代理回归。分类真实冲突、重读失败、未知写入、服务端排序与末页回退已验证。
- **范围。** 本地证据位于 `web/test-results/ux-u3-u5/`。目录及偏好的新增冲突核对路径尚未逐页通过真实并发浏览器验收。受影响页面的原生缩放、细化对比度和最终产品确认待补。U2 的 D-01 按已接受偏差保留。
