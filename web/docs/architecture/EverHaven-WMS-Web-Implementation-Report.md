# EverHaven WMS Web 企业级工程审计与实施报告

> **状态：十三项方案已由用户确认｜实施尚未开始**  
> **日期：2026-12-10**  
> **目标仓库：** [Chris-co-shi/Everhaven-WMS](https://github.com/Chris-co-shi/Everhaven-WMS)  
> **用途：** Codex 实施任务书、工程约束来源、阶段验收依据。  
> **范围：** Web 管理端及必要的 Server 协同改造，不包含 PDA 技术选型与实现。

---

## 0. Codex 执行入口（将本报告作为任务上下文）

你正在维护 EverHaven WMS。它是一个以真实仓储业务为核心的标准化产品，采用 Java 模块化单体与 Vue Web 管理端。本报告是用户完成十三项讨论后的统一决策记录，而非待重新论证的技术选型草案。

**执行指令：**

1. 读取本报告、目标仓库当前工作区状态、已有 AGENTS.md、必要的源码及已有测试。以当前实际代码为准，识别与报告审计基线的差异；不要覆盖用户未提交的工作，不要擅自提交、推送或部署。
2. 按第十三章实施路线执行，首先完成阶段 0，并在基线清楚、阶段验收条件满足后推进阶段 1。阶段内自主实施，无需逐文件征求确认；跨阶段推进依据验收结果，涉及重大设计变更、不可逆数据操作、公共 Framework 改动、商业授权或范围扩大时必须停止并说明，等待用户决定。不得把所有阶段合成一次不可审查的大改动。
3. 报告中的确定决策直接落实；标注为示意的 API 路径、目录、字段、性能数据等，应结合实际源码确认，不机械复制。遇到已有实现，先复用并验证；发现缺陷，按风险修复，不为形式完整重复建设。
4. 优先修改真实项目中的功能。禁止独立 Demo、未使用的抽象层、万能 CRUD、完整自研表格或表单框架、无意义的兼容层、重复测试与重复文档。
5. 每个阶段保留一份简洁执行记录：实际变更、关键决策、已执行的验证及结果、阻塞项与风险、是否满足验收条件。未执行、失败或受环境限制的验证不得标记通过。不要大量输出源码、完整测试日志和重复分析。
6. 本报告第 12.5 节是 AGENTS.md 的约束内容来源。建立 `web/AGENTS.md`，保留 `../../../server/AGENTS.md` 已有规则并增量补充。不要用本报告整体替换现有工程规范。
7. 所有本轮数据库变更交付 SQL，最终尽可能合并为一份可审计的增量脚本；保留已执行的历史脚本，不引入 Flyway，不对真实生产数据库执行未经批准的操作。

最终目标是让现有登录、国际化管理、用户设置及计量单位分类等真实功能，在新架构下形成可操作、可验证、可持续演进的基础闭环，为后续 WMS 主数据、库存、入出库业务开发降低成本。

---

## 1. 工程审计与技术基线

### 1.1 审计结论

现有工程不是空白项目。Web 已具备 Vue 3、TypeScript、Vite、Pinia、Vue Router、Axios、Vue I18n、Reka UI、Tailwind、CVA、Lucide，以及设计 Token、主题、基础 UI 控件、登录和国际化管理页面。Server 已具备 Spring Security 本地认证、JWT、PostgreSQL 会话、刷新凭据轮换、全局 RBAC、认证审计、国际化持久化适配器与部分业务接口。

主要问题是这些能力尚未形成稳定的前后端联合契约、完整会话生命周期、数据库驱动的前端国际化闭环、统一组件集成及自动化质量门禁。

### 1.2 证据与限制

| 审计位置 | 已观察到的事实 |
|---|---|
| `../../package.json`、`pnpm-lock.yaml` | 已有 lint、format、type-check、build、Vitest 与 Vue Test Utils；未发现实际前端测试脚本及提交的测试文件；Node/pnpm 版本范围较宽，未配置精确 packageManager |
| `../../src/core`、`web/src/modules/` | 现有分包不是 FSD，已存在可复用的组件和基础设施 |
| `../../src/core/auth/session.ts`、`core/http/client.ts` | Refresh Token 内存存储、Access Token sessionStorage；已有单标签页刷新机制，但会话恢复和隔离不完整 |
| `../../src/core/design`、`core/ui/` | 已有 Token、主题与 UI，存在命名、尺寸及样式入口不一致 |
| `../../src/core/i18n`、`web/docs/internationalization.md` | 已有语言切换与本地资源；尚未发现完整运行时资源接口接入 |
| `server/wms-bootstrap/.../SecurityConfig.java` | 服务端默认拒绝、Bearer JWT、现有 CSRF 全局关闭；部分路径使用实时权限查询 |
| `server/wms-system/.../auth/` | 本地登录、刷新、退出、管理接口；当前未发现专用当前用户上下文接口 |
| `server/wms-bootstrap/.../i18n/` | JPA 读取/管理与 Spring 事务适配器已存在 |
| `../../../server/wms-system/src/main/resources/db/migration` | 已有 SQL 文件；用户明确尚未引入 Flyway，不能由目录名推断迁移已经自动执行 |
| `../../../server/AGENTS.md` | 已有错误处理、Java 中文 Javadoc、后端分页规范；Web 对应规范未发现 |
| 仓库根目录 | 审计时未发现 CI Workflow 或完整生产部署配置 |

相关源码入口：[Web](https://github.com/Chris-co-shi/Everhaven-WMS/tree/main/web)、[Server](https://github.com/Chris-co-shi/Everhaven-WMS/tree/main/server)、[EverHaven Framework I18n](https://github.com/Chris-co-shi/everhaven-framework/tree/main/everhaven-i18n)。本报告基于先前仓库静态审计及讨论记录；未执行本轮实际构建、联调、性能、视觉、部署测试，也未修改源码。实施必须先确认最新工作区，不能假设这些问题仍然全部存在。

### 1.3 最终技术栈

| 领域 | 选型及原则 |
|---|---|
| 核心 | Vue 3 / TypeScript / Vite / pnpm / Vue Router |
| 状态 | Pinia（客户端状态）；TanStack Vue Query（服务端状态） |
| 通信 | Axios / OpenAPI / openapi-typescript |
| 运行时校验 | Zod，针对重要边界，不重复验证每个 DTO |
| 表单 | @tanstack/vue-form + Zod |
| 表格 | Vxe Table 4.x 开源核心，按实际兼容性选择版本 |
| UI | Reka UI + EverHaven UI + Tailwind CSS + CSS Variables + CVA + tailwind-merge + Lucide |
| 国际化 | Vue I18n + EverHaven Framework I18n + 数据库 |
| 数值与时间 | Decimal String；精确计算按需引入 decimal.js；Intl 优先 |
| 架构检查 | Steiger + FSD 插件；必要时补充 ESLint 规则 |
| 测试 | Vitest / Vue Test Utils / Playwright，风险驱动；后端 JUnit、Mockito、AssertJ、真实 PostgreSQL 集成验证 |
| 后端 | 保持当前 Java 25、Spring Boot 4.x、Spring Security、Spring Data JPA/Hibernate、PostgreSQL、EverHaven Framework；不因本次改造擅自升级主版本 |
| CI 与部署 | GitHub Actions、Nginx、Docker（按部署条件使用 Compose） |

Node 以 24 LTS 为建议基线，选择与依赖兼容且经构建验证的具体版本，固定 pnpm 版本及 CI 环境；锁文件冻结安装。新增依赖前检查 peerDependencies、许可证、维护状态与漏洞，必要时查阅官方文档和源码。不要盲目升级到最新版，也不要求所有普通依赖逐一精确锁版本（lockfile 保证可重复安装）。

已替换的 TanStack Table、VeeValidate **不引入**。不并行维护两套表格或表单引擎。现有组件复用优先，不做全项目重写。

## 2. 实际缺陷与工程风险整改

| 项目 | 审计证据/风险 | 整改要求及验收 |
|---|---|---|
| 路由保护 | 仅部分子路由声明会话要求 | 默认需认证，公开路由显式登记；直接访问业务 URL 不得绕过保护；安全恢复原目标 |
| HTTP Header | `http.request({...config, headers})` 可能覆盖调用方 headers | 正确合并，保留 Content-Type、幂等键等调用参数，认证与语言头按统一策略保护；实际网络请求验证 |
| 会话隔离 | 请求等待 refresh 后可能读取另一用户的会话 | 会话代际/身份边界；旧请求不得使用新用户凭据，旧响应不得污染新用户缓存；退出/切换取消或忽略 |
| 会话持久性 | refresh 凭据仅在内存，页面重载无法持续续登 | 按第 5 章改造，不将凭据长期放入 JS 可读存储 |
| 版本冲突 | 前端已有错误分支未覆盖 Server 约定 `DATA_VERSION_CONFLICT` | 按稳定错误码分类，提供重新读取与核对入口，不盲目重试写入 |
| 分页 | 部分现有管理页采用本地分页 | 所有分页由服务端完成，调用统一 PageQuery/PageResult；小型选项可以不分页，但不允许伪装为前端分页 |
| 数值输入 | `Number('')` 等转换可能将空值变成零 | 空、零、非法值独立；业务小数使用字符串与精确计算 |
| 远程选择 | 每次输入请求、清除或异步响应顺序存在风险 | 防抖、取消、最新请求生效、正确处理清空及选中项解析 |
| UI/I18n | 部分硬编码中文、标题字段约定不一致 | 统一 Message Key；前端不维护业务运行时静态字典 |

上述问题先核实当前源码；已修复者保留并验证。不要把潜在风险描述成已发生的生产事故。

## 3. FSD 2.1：Pages First 架构

### 3.1 层级与职责

依赖方向：`app → pages → widgets → features → entities → shared`，高层可直接依赖任意低层，低层不得反向依赖。App 与 Shared 按 Segment 组织，其他层按 Slice 组织。相同层不同 Slice 默认隔离；Entities 的 `@x` 仅在实际领域关联确有必要、说明理由后采用。无循环依赖、无跨 Slice 深层导入。

```text
web/src/
  app/                  # 启动、Provider、路由、全局装配、布局
  pages/                # 完整页面，优先保留页面内 ui/api/model/lib
    sign-in/
    locale-management/
    message-management/
    user-preferences/   # 随功能建设
    uom-category/       # 真实参考页面
  widgets/              # 有实际复用价值的界面区域，按需出现
  features/             # 有实际复用价值的用户行为，按需出现
  entities/             # 稳定复用的领域能力，按需出现
  shared/
    api/                # HTTP、传输契约、generated 类型
    auth/               # 无上层业务依赖的认证基础设施
    config/
    i18n/
    lib/
    styles/
    ui/
```

目录为建议蓝图，不要求预建空层或空 Segment。原 `core`/`modules` 迁移后不长期并存为另一套架构。内部引用使用相对路径，跨 Slice 使用明确 Public API；禁止全局 Shared 巨型 barrel，避免将每个 DTO、数据库表变成 Entity，或每个 CRUD 按钮变成 Feature。提取公共业务能力前说明实际复用、职责及成本；涉及跨 Slice 公共契约或大范围重构时先确认。

### 3.2 迁移映射

`core/design → shared/styles`；`core/ui → shared/ui`（业务组件留在所属 Page）；`core/http → shared/api`；`core/i18n → shared/i18n`；`core/layout → app/layouts` 或经证实可复用的 Widget；`core/auth → shared/auth + app 装配`；`modules/auth → pages/sign-in`；`modules/system/i18n → 对应 Pages`；`router.ts → app/router`。

HTTP Client 不得为了取得 Entity 层用户状态而破坏依赖方向；通过 Shared 认证协议或 App 注入接口装配。Steiger 建立正反例验证，确认合法依赖通过、禁止依赖失败，避免把工具默认规则等同于全部架构决策。

参考：[FSD 文档](https://feature-sliced.design/)、[Steiger](https://github.com/feature-sliced/steiger)。

## 4. 现代化基础技术与前后端契约

### 4.1 状态所有权

| 数据 | 权威来源 | Web 管理方式 |
|---|---|---|
| 用户身份、权限 | Server | 认证上下文/运行时状态 |
| Access / Refresh Token | Server 签发/会话 | 内存 / HttpOnly Cookie |
| 库存、主数据、单据 | Server | TanStack Vue Query |
| 单据编辑草稿 | 当前编辑会话 | TanStack Form |
| 表格交互 | 当前页面 | Vxe Table + 受控页面状态 |
| 用户偏好 | Server 数据库 | Pinia + 必要本地缓存 |
| 翻译资源 | Server 数据库 | Vue I18n 运行时资源 |
| 查询条件 | 当前页面 | Route Query 或页面状态 |
| 局部 UI | 当前组件 | Vue ref/reactive |

QueryClient 在 App 装配，具体 query/mutation 随所属 Slice；不建立全局业务 query 仓库，不把 Query 数据复制到 Pinia。缓存隔离用户/会话/仓库；退出、账号切换或权限范围变化时清除相应缓存并取消或隔离旧请求。查询重试有界；401/403 与业务拒绝不盲重试；关键业务写入默认不自动重试、不做乐观库存更新。

### 4.2 OpenAPI：前后端共同负责

服务端 Controller/DTO、Bean Validation、Jackson 实际序列化、Security 定义与稳定错误码共同构成契约。选择兼容 Spring Boot 当前版本的 Springdoc 方案；导出可复现的 OpenAPI JSON，通过 openapi-typescript 生成 `shared/api/generated` 类型。业务 API 在对应 Slice 内使用生成类型及 Axios。生成文件不得手改，不得用 any 或断言掩盖契约不一致。CI 检查生成结果及不兼容变更；若采用 oasdiff 等工具，应验证其适配性。

| 传输契约 | 规则 |
|---|---|
| Result | 复用 EverHaven Framework，不新造响应协议 |
| 分页 | 复用 PageQuery<T>/PageResult<T>，服务端校验上限、过滤、排序与数据权限 |
| 业务错误 | 保持 server/AGENTS.md：业务拒绝 HTTP 200，按 Result.code 识别；HTTP/解析/绑定/系统故障按实际状态处理 |
| 版本冲突 | 识别 DATA_VERSION_CONFLICT 等稳定码，刷新/人工核对，不自动覆盖 |
| 字段错误 | 结构化 violations，见第 8 章；先评估已有 Result 是否可承载 |
| Snowflake ID / 长整型版本 | 不损失精度；ID 使用 String，可能超 JS 安全整数范围的版本也用 String，实际响应验证 |
| Decimal | Decimal String；明确精度、舍入、空值语义 |
| 日期 | YYYY-MM-DD，用于业务日期 |
| 时间点 | ISO 8601 含偏移或 UTC，区分业务日期和时刻 |
| 权限、状态、动作 | 稳定机器可识别 Code，不使用译文作为判断条件 |
| 请求关联 | 复用 RequestCorrelation |
| 幂等 | 关键仓储写入采用明确业务操作标识，随实际库存业务落地 |

Axios 保留；处理取消、会话隔离、超时、异常响应、HTTP 304 的特殊语义。Zod 用于不可信边界（认证、存储、配置、Bundle、导入、复杂表单等），不把全部后端 DTO 手工重复一遍。任何 Framework 公共协议调整均须单独批准。

## 5. 认证、权限、菜单与应用生命周期

### 5.1 本地认证保留，Web 凭据安全改造

保留 Spring Security、JWT、PostgreSQL 服务端会话、Refresh Token hash/一次性轮换、撤销与审计。Access Token 内存，Refresh Token HttpOnly + Secure Cookie。生产 HTTPS 同源 `/api`；明确 Cookie Path、SameSite、生命周期及清理策略，登录/刷新/退出等相关入口设计并验证 CSRF 防护，不能沿用全局关闭 CSRF 的现状而不做安全分析。不要把 refresh token 返回给 Web JavaScript，也不要记录密码、Token 或敏感请求体。

保留默认 Access Token 15 分钟、绝对会话 8 小时，支持部署配置；刷新不得延长绝对期限。密码重置、停用、撤销等由服务端决定会话有效性。权限撤销不必结束有效认证，但后端立即拒绝对应操作。Logout 必须考虑 Access Token 已过期时如何安全撤销会话；退出响应不明时本地先隔离旧身份并提示服务端撤销结果，不能谎报成功。

### 5.2 并发、异常和启动流程

单标签页 Promise Single Flight；跨标签页优先 Web Locks + BroadcastChannel，验证目标 PC 浏览器与 HTTPS 环境支持；如有兼容性缺口，设计安全替代，不用脆弱的 localStorage 伪锁替代服务端原子控制。获取锁后重新检查会话，避免使用已轮换凭据。认证、退出、账号切换通知需避免广播敏感长期凭据。服务端刷新凭据原子消费是最终保障。

区分明确失效、网络不可用、结果未知。一次性 refresh 请求响应丢失时不可盲目重放旧凭据，无法安全恢复则重新登录。业务请求只允许在明确未执行且语义安全时受控重发；关键写入不能依赖通用拦截器自动重试。

启动顺序：初始化运行配置（若需要）、主题/语言偏好 → 公开启动资源 → 恢复/验证会话 → 当前用户及权限、菜单、用户偏好与业务 Bundle → Ready。状态至少能区分 Initializing、Anonymous、Authenticated（上下文未就绪）、Ready、Expired、Unavailable；无需引入状态机框架。权限获取失败不默认放行。登录跳转目标仅允许合法内部路由。

### 5.3 用户、权限与动态菜单

- 保留全局 RBAC 实时后端授权；区分系统准入、页面/操作权限、仓库数据权限、业务状态约束。前端 `can(code)` 仅改善 UX，不作为安全边界。
- 新增当前用户上下文接口（如 `GET /auth/me`），提供身份与稳定权限/角色信息。用户偏好维护由独立接口负责，不将权限、偏好等易变数据塞入 JWT。
- 前端静态注册合法路由；后端维护菜单层级、顺序、可见性、名称 Message Key、稳定 routeName、相关权限。不允许后端任意指定 Vue 文件路径、动态执行代码。缺失或非法 routeName 安全处理。
- 仓库级数据权限随真实组织/仓库模型建设，不提前设计未验证的权限表；服务端在查询/统计/操作时最终校验。

验收：直接 URL、刷新页面、并发请求、多标签页刷新、账号切换、撤销权限、退出（含过期 Access Token）、网络异常、安全 Cookie/CSRF 均通过真实联调。不得仅依赖 Mock 宣称完成。

## 6. 企业级 UI、Design System 与以人为中心的设计

### 6.1 设计系统与组件治理

保留现有视觉风格和 Token 分层：Primitive → Semantic → 必要的 Component Token → Tailwind Theme/组件。统一原 `--mom-*` 命名为 EverHaven 命名空间（具体前缀统一即可，如 `--eh-*`）；原始色阶仅由语义层映射，不被业务组件直接消费；统一交互状态、字体、间距、圆角、阴影、motion、focus、z-index、断点和控件高度。

审计发现 Token 定义 28/34/40px 而部分组件实际 36/38/46px；Button 的 CVA/Tailwind 与 ui.css 存在重复样式入口，`variant/theme/mode` 语义重叠、`round` 声明未使用；Input 有兼容属性重复。修复契约与样式冲突，统一主要控制入口，不强制一切使用 Tailwind。迁移期间保留必要兼容，最终删除无使用价值的旧入口。

Reka UI 负责原语交互与焦点，Tailwind/Token 负责视觉，CVA 管理变体，Lucide 统一图标。公共 Button、Input、Dialog、Select 等按实际需求保持稳定；页面专属交互可直接使用 Reka，禁止包装全部组件或无需求预建组件。Storybook、独立 npm UI 产品暂缓。

主题 Light/Dark/System；密度 Compact/Standard 两档，独立于主题。PC 参考控件高度 28–32/36–40px、表格行高 32/40px，实际以真实页面校验为准，满足可操作性和合理视觉密度，不要求所有控件同高。PDA Touch 模式不建设。

### 6.2 视觉对齐（强制）

统一标题、表单、查询栏、表格、工具栏、操作区和分页的对齐基准；同一行控件高度、字体、图标尺寸、间距协调；数字右对齐并采用 tabular-nums 等适当特性；表头与对应列一致；错误文案换行不能造成严重错位或被截断；禁止通过到处写负 Margin、任意像素偏移、`!important` 掩盖布局设计缺陷。优先 CSS Grid/Flex 与统一 Token。横向滚动限制在合理内容区，不破坏页面整体。

### 6.3 人机交互（强制）

先识别使用者、任务、频率、上下文、可自动获取的信息、误操作恢复方式，再设计 UI。以业务任务而非数据库表/CRUD 接口组织页面：减少重复选择与输入；合理默认；高频操作直接展示；低频功能渐进披露；支持自然键盘录入；详情返回保留查询与滚动；未保存离开提示；错误定位清楚；网络异常保留草稿；结果未知必须持续可见并允许核对。

统一 Loading/Empty/Error/Readonly/Disabled、Toast/Inline Error/Alert/Dialog/状态标签语义。不是所有操作都开弹窗、不是所有删除都使用同等强度的确认。关键写入超时不能用消失的 Toast 误导用户重试。

以 WCAG 2.2 AA 为设计目标而非已获认证：清晰焦点、合理 Tab 顺序、Dialog 焦点约束及恢复、图标按钮可访问名称、状态不只靠颜色、对比度与减少动画偏好；真实浏览器检查。参考 [WCAG 2.2](https://www.w3.org/TR/WCAG22/)。

## 7. 企业级表格：Vxe Table

### 7.1 确定选型与边界

使用 Vxe Table 开源核心，优先官方 API、Slot、Renderer、插件。不要自研表格逻辑、虚拟滚动、编辑引擎，也不封装全部 Vxe Props、重新创造万能配置协议。薄适配只解决统一主题、服务端分页、国际化、基础默认配置、错误状态。允许业务页面直接使用公开高级能力。

开源核心 MIT 许可与商业插件分别审查；保留许可证声明。允许独立实现相似功能及扩展开源核心，但禁止复制未授权商业源码、绕过授权。优先独立扩展，Fork 最后考虑；某功能自行维护成本高时再评估合法商业授权，不默认引入商业插件。实施前核实所选版本的许可证及免费/付费功能边界。

参考：[Vxe Table 官方仓库](https://github.com/x-extends/vxe-table)、[文档](https://table.vxeui.com/)、[Vben Admin](https://github.com/vbenjs/vue-vben-admin) 的集成思想（不照搬其架构）。

### 7.2 查询型表格

Page 管理查询参数、列定义及业务操作；Query 负责请求与缓存；Vxe Table 负责渲染/交互；Server 负责过滤、排序、分页、权限及统计。第一阶段支持服务端分页/筛选/排序、选择、固定表头/必要固定列、合理列宽、横向滚动、自定义渲染、加载/错误/空数据、手动刷新及国际化。根据实际所选版本验证免费能力，不自行实现不需要的高级功能。

改变筛选、排序、page size 时回到第一页；刷新保留条件与页码；删除末条记录修正页码；返回列表恢复上下文；默认表头全选只选当前页，换页/筛选/切仓清理选择，批量操作展示数量；使用稳定业务 ID 而非数组下标。跨页全选或全部查询结果操作需要独立后端能力与明确确认。服务端排序字段允许列表、稳定次级排序、分页上限、权限先于统计；并发变化时不承诺 offset 分页快照一致性。

列宽调整、列顺序/显隐、查询方案保存、个性化持久化、多列排序、跨页选择、导出、虚拟滚动等按真实需求及性能证据演进。导出与全部查询统计由后端按权限处理，明确导出范围；不同计量单位不可简单合计。不要为了虚拟滚动下载全表。

### 7.3 单据编辑表格

查询型 DataTable 与 EditableGrid 概念分离，但共用 Vxe 引擎。首个真实入库单再验证行编辑、连续录入、增删行、稳定临时行标识、单元格/行级/整单校验、精度、失败恢复及键盘导航；Page 持有业务实现，复用证据充分后再提取，不提前构建通用 Excel 引擎。Excel 式区域选择、多行粘贴、撤销、公式等不作为本轮强制能力；确需商业功能时独立评估。

## 8. 企业级表单：TanStack Form + Zod

- TanStack Form 管理字段、dirty/touched、动态数组、校验与提交；Zod 负责必要 schema；Reka/EverHaven UI 提供控件和布局；Vxe Table 提供明细编辑；TanStack Query Mutation 负责服务端通信。禁止再造 `useEverHavenForm` 引擎或全局动态表单平台。
- 主子表采用单一草稿数据源。Vxe 编辑通过受控适配更新 TanStack Form，避免在 Pinia/Form/Grid 同时维护独立草稿并互相 watch；实际验证 Vxe 是否原地修改对象及如何同步，不能假定集成自然成立。
- 前端格式、必填、范围、字段关联等校验改善体验；后端最终负责唯一性、有效性、权限、库存、状态、版本与事务。Zod 校验不等于数据转换已应用，提交显式使用正确解析结果。
- 首次输入避免过早报错；失焦或纠错适时校验；异步校验防抖并隔离过期请求；提交完整校验；首个错误定位，失败保留草稿。简单字段 Dialog，中等复杂度 Drawer 或页面，主子表优先完整工作页面，具体以人机体验决定。
- 结构化字段错误示意：`Result.data.violations = [{field:"details[22].quantity", code:"INVALID_QUANTITY", message:"..."}]`；与后端协商具体错误契约和参数；不要擅自修改 Framework。使用提交快照和稳定行 ID 映射错误，避免增删/排序导致错误错位。全局业务错误、版本冲突、结果未知分别处理。
- 校验产生稳定 Key/参数，语言切换能够重新渲染；不长期保留独立的 Zod 语言字典。FormField/Label/Message/Description/Section/Actions 仅按实际共性轻量建设，可参考 shadcn-vue Field，不复制完整实现。业务 Schema 留在对应 Page。

参考：[TanStack Form Vue](https://tanstack.com/form/latest/docs/framework/vue/overview)、[Zod](https://zod.dev/)、[shadcn-vue](https://www.shadcn-vue.com/)。

## 9. WMS 专用前端能力与边界

Web 是 PC 管理端，PDA 独立跨平台规划，不在本轮实现或验收范围。后端保持客户端无关，Web Cookie 认证不强制未来其他客户端采用相同方式。PC 外接扫码、标签及打印按真实业务需求决定，不提前建设设备平台。

| 能力 | 工程约束 | 时机 |
|---|---|---|
| DecimalInput / QuantityInput | 字符串精度、空值区别、合法格式、换算/舍入规则后端确定，账务最终后端复核 | 通用数值基础与具体业务 |
| ReferenceSelect | 远程查询、后端分页、取消/防抖、解析已选项、失效历史引用、关联过滤、权限、错误恢复 | 基础改造 |
| 物料/仓库/库位/单位选择 | 少量数据普通 Select，大量远程 Combobox，多条件库存选择可用 Vxe 面板；业务组件按 Pages First | 对应业务 |
| 仓库上下文 | 减少重复选择，清理旧仓缓存；不是权限凭证，跨仓调拨不能错误限制为单仓 | 仓库业务 |
| 状态与 availableActions | 复杂单据可由服务端提供稳定动作 Code，服务端最终判断，不要求普通列表每行额外查询 | 单据业务 |
| 库存写入可靠性 | 防重复点击、幂等键、事务、乐观锁、结果核对、请求关联/业务审计各司其职 | 库存事务业务，P0 风险 |
| 网络异常 | 明确失败保留草稿，未知结果不重试，恢复时重新验证业务状态，旧缓存明确提示 | 基础与真实业务 |
| 导入/导出、标签、打印 | 成熟库优先，服务端校验/权限/生成；依据设备与真实场景选型 | 按需 |

库存数量、批次号、条码、业务编码等不能随意 Number() 转换；条码前导零须保留。关键库存写入的幂等、版本、事务不是相互替代的机制。业务状态示例不作为正式领域模型，不提前锁定收货、上架等状态流转。不要建设工作流引擎、完整离线系统或未来 PDA 设备 SDK。

## 10. 数据库驱动国际化与独立用户偏好

### 10.1 复用已有 Framework

Framework 已有 `I18nRuntimeService`（一致性视图内批量构建 Bundle）、`I18nBundle`（扁平不可变译文快照）、`I18nManagementService`、`StoreI18nMessageResolver`、`I18nFallbackPolicy`、`I18nMessageFormatter`、`I18nChangePublisher` 与 `I18nUnitOfWork`。WMS 已有 `JpaI18nReadStore`、`JpaI18nManagementStore`、`JpaI18nLocalePolicy`、`SpringI18nUnitOfWork` 与 `i18n_locale/message/translation`。优先完成宿主装配、HTTP、缓存与 Web 集成，不重新实现解析器、回退或事务 SPI。验证实际使用的 `0.0.1-SNAPSHOT` 构件与 Framework 仓库源码一致，不能以源码存在推定当前运行构件具备该能力。

正常 UI 文案及业务消息的唯一权威来源为数据库。业务数据名称属于领域模型，不把物料/仓库名称当通用 UI Key；Framework classpath 技术错误与最小启动/网络应急资源可以独立存在，但不得演变成正常业务文案的第二套字典。前端不维护长期静态业务词典，第三方内置语言包仅可作为数据库资源初始化来源。公开资源不包含敏感内部说明、管理上下文或权限信息。

### 10.2 运行时接口与资源加载

| 接口示意 | 访问要求 | 功能 |
|---|---|---|
| GET /i18n/runtime/locales | 公开 | 启用语言、默认语言 |
| GET /i18n/runtime/bootstrap | 公开 | 登录及启动所需允许公开的资源 |
| GET /i18n/runtime/bundle | 认证 | 完整业务 Bundle |

优先登录资源 + 完整业务 Bundle，不提前建设分模块加载。现有 Runtime Service 会读取全部启用消息；公开 bootstrap 必须使用明确公开 Key 范围（例如受控允许列表）过滤或读取，不直接公开完整 Bundle。正常响应复用 Result 与 `requestedLocale/effectiveLocale/messages` 结构，路径为建议。选择合法 BCP 47 标签，以后端启用语言、默认语言和 Framework 回退策略为准，不把所有非中文语言硬映射 en-US。回退由后端统一处理（有效语言及父级 → 基础语言及父级 → Key）；Vue I18n 负责运行时资源与渲染，不另造不一致的回退机制。

统一数字位置占位符 `{0}`、`{1}`，校验跨语言参数集合与特殊字符。Framework 的纯文本/JDK 格式与 Vue I18n 特殊语法（如 `@`、`|`、括号）存在兼容边界，采用轻量适配及真实测试确保一致，翻译人员无需学习 Vue I18n 内部语法。禁止把译文当可信 HTML 或直接 v-html。对缺失 Key 建立可诊断的回退/提示，不静默生成错误文案。

Vxe Table、Zod、TanStack Form、Reka、Router、通用组件统一接入数据库文案；验证所选版本内置文案覆盖接口，存在无法覆盖的第三方限制时明确记录和评估，不擅自改依赖源码。语言切换应原子更新资源、有效语言、Accept-Language 和界面；旧请求不能覆盖新语言。已有错误文案能用新语言重新渲染，后端错误消息按请求语言返回；缺乏重新格式化参数的历史错误应有明确策略。

### 10.3 缓存与资源更新

单体阶段采用必要的进程内缓存，不强制 Redis。复用提交后 `I18nChangePublisher` 事件，真实数据库提交后失效受影响 Bundle；回滚不得通知。基础语言/父级/默认语言变化可能影响全部语言，不能只清当前语言；语言配置变化由宿主失效。避免旧读视图在失效后重新写回缓存，提供可验证的竞态保护和有限的过期补偿。未来多实例按需补充跨实例失效，不本轮建设消息平台。

HTTP ETag + If-None-Match；版本基于完整有效内容及实际影响因素，不以单消息 version 充当 Bundle 版本。304 无响应体，HTTP Client 不按普通 Result 解析；使用浏览器 HTTP 缓存或显式缓存方案时保持一致、避免重复缓存/条件请求冲突。登录前公开资源与认证资源分别控制缓存范围，不能泄露私有数据。启动/切换语言/页面重新激活或合理周期检查，管理员保存后当前端立即刷新；不要求所有客户端即时同步，SSE 暂缓。

### 10.4 独立用户偏好（System 业务模块）

Auth 负责身份，I18n 负责资源，Preferences 负责使用习惯。后端维护系统默认配置、用户覆盖值及最终生效值；仅存必要覆盖值，不给每位新用户复制整套默认配置；允许当前会话临时覆盖。用户主动修改后即时应用并同步服务端，跨设备恢复；本地只保存必要偏好缓存，不泄露上一个用户的个人配置。保存失败明确反馈，不假装已同步。时间和数字格式优先根据 locale 推导，可选覆盖。

| 分类 | 建议字段 |
|---|---|
| 区域化 | locale、timeZone（IANA ZoneId）、dateFormat、timeFormat、numberFormat（结构化合法选项） |
| 外观 | theme（light/dark/system）、density（compact/standard） |
| 业务 | defaultWarehouseId（仓库模型及权限成立后启用） |
| 操作 | defaultPageSize（后端允许范围） |

建议接口组（路径和 DTO 以实现评审为准）：

| 方法及路径 | 职责 |
|---|---|
| GET /system/preferences/defaults | 系统默认配置；仅公开启动需要的子集，完整读取按权限 |
| PATCH /system/preferences/defaults | 管理员变更默认值 |
| GET /system/preferences/me | 用户覆盖值与最终配置 |
| PATCH /system/preferences/me | 局部更新，区分未传/清除覆盖，避免并发覆盖 |
| POST /system/preferences/me/reset | 恢复继承默认值 |
| GET /system/preferences/options | 可选配置项与允许值 |

后端负责持久化、校验、继承、授权，默认仓库必须有权限；用户身份以当前认证为准，不接收任意 userId 作为个人配置目标。不要建设任意 KV 配置平台，不将偏好写进 JWT。登录前浏览器有效偏好 → 公开系统默认；登录后用户主动选择 → 服务端用户偏好 → 系统默认，明确如何处理登录前临时语言选择，避免无声覆盖。个人设置中心提供常规、语言与区域、外观、恢复默认，表格个性化按需；仓库尚无模型时不预建无意义的配置字段或假功能。

用 Intl 展示日期、时区、数值；传输仍使用 ISO 日期/时间点及标准 Decimal String，不能用展示格式参与业务计算。Intl 数值格式化需验证大数与精度，不先转 Number 造成损失。

### 10.5 SQL 资源交付（用户最终修订）

**不引入 Flyway，但必须生成 SQL；本轮同一阶段/交付范围内的变更尽量合并为一份可执行的 PostgreSQL 增量脚本。**

- 开发页面时同步声明稳定 Key、上下文与初始译文，数据库资源随代码交付；新 Key 可增量导入，已有客户译文默认不覆盖，未使用资源审核后停用，不自动删除。构建/CI 检查静态可确定的 Key 与初始化资源，动态 Key 明确列出允许来源，不制造巨量无效测试。
- 统一脚本包括 DDL、索引/约束、认证会话、权限菜单、用户偏好、语言与消息初始化等本轮实际变更，按依赖关系组织，中文注释分区；优先适用的事务及安全幂等；不掩盖 schema drift 或无条件吞异常。
- 最终路径示意 `server/scripts/wms-foundation-upgrade.sql`，结合现有仓库约定确定。阶段中可保留必要工作草案，但最终交付尽量一份，不留下重复执行的碎片脚本。已执行的历史脚本保持不可变，不把所有历史 SQL 永久合并到一个不断覆盖的文件。若确有不能在事务中执行或必须分段的 PostgreSQL 操作，说明理由并安全处理。
- 验证真实 PostgreSQL 目标基线、升级及必要的重复执行场景，保留用户已维护数据。执行前置条件、备份、恢复说明明确；不在启动时无条件重置、不自动对生产库执行。

验收：登录前切换语言；新增合法语言无需修改前端映射；修改数据库译文不重建前端即可生效；所有正常页面和第三方可配置文案统一更新；占位符/特殊字符一致；事务回滚不错误更新；用户偏好跨设备恢复、清除覆盖生效；资源不可用有最小应急反馈；SQL 保留现有译文与业务数据。

## 11. 质量工程、生产部署与风险驱动验证

### 11.1 工程门禁

保持 ESLint、Prettier、EditorConfig、TypeScript（已有 noUncheckedIndexedAccess，核查继承 strict）、pnpm lockfile。建议命令职责：lint/format:check/type-check/architecture:check/api:check；check 聚合静态检查；verify 聚合必要测试；build 只生成生产产物；E2E 可独立执行。CI 确保验证通过后才能交付。命令命名按现有习惯调整，避免同一检查重复执行。开发插件限定实际需要，不将开发调试能力带入生产。

### 11.2 风险驱动测试（用户特别要求：减少单元测试与 Token 开销）

不追求覆盖率数字，不每类配一个测试，不测试第三方框架已保证的简单行为，不大量 mock CRUD、DTO、Getter、Setter、静态渲染、简单表单必填规则。保留已有有效测试。新增测试须说明实际风险；对同一风险选择最有效的验证层，避免多层重复。

| 验证方式 | 策略 |
|---|---|
| 静态与架构检查 | 全量自动执行 |
| 单元测试 | 选择性：精确数值、换算、复杂状态、关键纯逻辑、已有关键缺陷 |
| 组件测试 | 选择性：复杂交互或公共组件契约、竞态等 |
| API 契约 | OpenAPI 与真实 HTTP 响应一致，不能用 Mock 代替真实接口 |
| 后端集成 | 真实 PostgreSQL；认证、权限、事务、并发、幂等、SQL 升级等高风险场景；Testcontainers 或可验证的隔离数据库环境 |
| E2E | Playwright 核心闭环，最终连接真实 Server/DB；异常可定向模拟但不能以模拟替代真实行为 |
| 视觉 | 重要页面真实浏览器截图和交互检查；视觉回归自动化按价值引入 |

优先复用现有测试与环境，开发时运行变更相关测试，阶段验收及 CI 执行必要完整验证。测试输出优先摘要，失败再查相关日志；禁止读取大量无关成功日志。测试数量由风险决定，安全、库存一致性与业务事务不能因节省 Token 而省略必要验证。不要为测试框架迁移、测试覆盖率或报告数量单独创建工程阶段。

最小核心验证集合：认证登录/续登/退出/跨标签页/账号隔离/撤权；HTTP 错误分类与会话隔离；I18n 资源切换/失效/模板；Preferences 继承与更新；真实 UOM Category 查询/分页/新增/修改/冲突/删除；公共远程选择竞态与空值/精度；关键页面实际视觉及交互。库存事务测试随库存业务落地，不提前编写未有模型的测试。

### 11.3 真实浏览器与人机验收

PC Chrome/Edge 为主，Safari 兼容检查；建议 1280×720、1366×768、1920×1080，100/125/150% 缩放，Light/Dark、Compact/Standard、中英文及长译文、键盘/鼠标、Loading/Empty/Error/Readonly。按代表性组合覆盖高风险布局，不机械跑所有排列组合；PDA 不在范围内。

核查控件对齐、表头/内容、重叠与裁切、异常留白、重复步骤、键盘连续录入、错误定位、详情返回、控制台和网络。截图是证据之一，不是完成证明。对重要页面执行真实任务路径，不能只编译通过或只看静态截图。

### 11.4 CI/CD、依赖与安全

GitHub Actions 优先：固定 Node/pnpm/JDK、冻结安装、Web/Server verify、API 契约、构建、必要真实集成/E2E、安全扫描、产物与简洁测试报告。第三方 Action 尽量固定完整 commit SHA，最小权限、Secrets 保护，禁止日志泄露。遵循仓库权限限制；当前环境不支持 CI/私有依赖凭据时明确阻塞，不伪造通过。自动生产 CD、Kubernetes、GitOps 暂缓，测试环境部署在有条件时建设。

HTTPS、CSP（根据 Vxe/动态样式等真实行为验证）、CSRF、XSS、同源/CORS 最小开放、敏感日志治理、生产 sourcemap 不无控制公开。pnpm audit/Dependabot、成熟 Java SCA、容器采用时 Trivy、开源许可治理。对实际可利用且影响系统的高危漏洞阻止发布；其他风险记录适用性、缓解、负责人/复审期限，不盲目升级全部依赖，不为绿灯忽略漏洞。认证和生产安全配置必须实际验证。

### 11.5 部署与性能

Nginx HTTPS + Vue dist 静态资源 + `/api` 反代 Spring Boot + PostgreSQL；Docker/Compose 按环境采用。`vite preview` 不是生产服务。使用同一构建产物适应不同环境，API 地址通过同源代理管理；客户端环境变量不可存秘密，后端密钥/数据库密码通过受控环境配置，运行时配置文件仅在确需时引入。

index.html 重新验证；内容哈希资源长期缓存；Bundle ETag；个人信息与认证资源不得公共缓存，Token 响应 no-store。原子发布、合理保留旧静态 Chunk，避免正在使用的旧页面加载失败；数据库与 API 变更考虑旧版兼容与恢复，不能把应用回滚等同数据库无损回滚。上线前备份恢复演练、健康检查、SQL 实际验证。

性能以真实业务操作为准：路由懒加载、初始化合理并行、服务端分页与索引、查询取消、表格内置优化、避免明细对象复制及过量 watch、资源缓存、内存释放。建议初始数据规模库存十万、流水百万、表格 20/50/100 行、单据明细 100/500 行；仅作为后续实际业务性能验证参考，不是本轮要求造出不存在的库存功能或已确认的 SLA。记录设备、数据、耗时和瓶颈，根据测量决定优化，不凭空规定 100ms 或追求 Lighthouse 分数。

### 11.6 可观测与恢复

复用 `RequestCorrelation`，前后端错误反馈与日志可关联 Request ID；保留 SLF4J、结构化日志，评估/完善 Spring Boot Actuator 与 Micrometer，健康/指标端点限制访问；Web 全局错误捕获记录错误分类、版本、请求标识，不采集 Token、密码或完整敏感业务数据。业务审计与技术日志分开。Prometheus/Grafana/Sentry 按部署实际需要评估，OpenTelemetry/ELK/分布式追踪暂缓。数据库备份、恢复说明、构建产物回滚与上线前验证不能省略。

参考：[Vite 部署](https://vite.dev/guide/static-deploy.html)、[Playwright](https://playwright.dev/)、[GitHub Actions 安全](https://docs.github.com/en/actions/security-for-github-actions)。

## 12. 整体架构、强制 AGENTS.md 约束及范围

### 12.1 整体系统蓝图

```mermaid
flowchart TD
    U[PC Web 用户] --> N[Nginx / HTTPS]
    N --> W[Vue SPA 静态资源]
    W -->|同源 API| N
    N --> S[Spring Boot 模块化单体]
    S --> SEC[Spring Security]
    SEC --> SYS[System / Auth / I18n / Preferences / Menu]
    SEC --> MDM[Master Data]
    SEC --> INV[Inventory 与后续仓储业务]
    SYS --> FW[EverHaven Framework]
    MDM --> FW
    INV --> FW
    SYS --> DB[(PostgreSQL)]
    MDM --> DB
    INV --> DB
    PDA[未来独立 PDA 客户端] -.独立规划.-> S
```

Framework 提供公共能力及 SPI，并不拥有 WMS 数据源或直接决定业务持久化实现。保留 Server 现有模块边界（wms-bootstrap、wms-system、wms-masterdata、wms-inventory、wms-api、wms-common），仅在实际需要时调整，不把架构图当作迁移所有后端模块的指令。

### 12.2 Web 调用链

```mermaid
flowchart LR
    P[Page] --> Q[Query / Mutation]
    Q --> A[Slice API + OpenAPI 类型]
    A --> H[Axios / Shared]
    H --> C[认证协调]
    C --> S[Spring Security]
    S --> CT[Controller]
    CT --> AS[Application Service]
    AS --> DB[JPA / PostgreSQL]
    P --> F[TanStack Form]
    P --> V[Vxe Table]
    P --> I[Vue I18n]
    F --> Z[Zod]
```

### 12.3 前后端联合改造范围

当前轮必需：公共 API 契约与错误/分页、Cookie Refresh Token 安全改造、用户上下文/权限与动态菜单、I18n 运行时接口/缓存、系统默认与个人偏好、SQL、质量门禁、必要部署与请求关联。仓库级数据权限的实际模型、单据 availableActions、库存幂等/事务、打印与导出等随对应业务落地；基础阶段只保持设计边界，不提前实现没有消费者的设施。

### 12.4 明确不建设

不引入 TanStack Table、VeeValidate、商业 Vxe 插件（未经批准）；不自研表格/表单引擎、独立 UI 产品、低代码/工作流平台、微前端、独立 IAM/BFF、离线作业平台、PDA 技术方案、Flyway、大规模单元测试、通用配置中心、Kubernetes/GitOps；Redis/MQ/SSE/Storybook/完整监控平台按实际需求，不作为本轮完成条件。不得因“企业级”而增加没有工程价值的设施。

### 12.5 AGENTS.md 必须固化的规则

以下内容应拆分为适合 Web 与 Server 的持久规则，尽量简洁，不复制整份实施任务书。保留 Server 已有错误处理、中文 Javadoc、分页等约束；冲突先报告。对适用于两端的规则应保持一致。

**Web 规则**

1. 使用已确认技术栈，FSD 2.1 Pages First。遵循单向依赖、Slice 隔离、Public API；无空层、无提前业务抽象、无循环/深层跨 Slice 导入。提取复用能力须有证据；重大架构变更需批准。
2. Query 管理服务端数据，Pinia 管理客户端全局状态，Form 管理草稿；禁止相同数据多份权威。HTTP 与认证隔离用户/会话；所有分页后端执行，禁止本地分页；使用实际 API 生成类型，不手改 generated，不用 any 掩盖错误。
3. Reka UI、Vxe Table、TanStack Form 等成熟能力优先。轻量适配，不包装所有 Props、不重造第三方能力、不擅自引入商业插件、遵守许可证。未使用组件不提前建设。
4. 人机交互优先：从任务和操作人员思考，减少步骤、重复输入与认知负担；视觉统一对齐、间距、高度、字体、状态、表格布局；不同主题/密度/语言/窗口实际验证。不得以编译通过代替 UI 交付。
5. Access 内存、Refresh HttpOnly Secure Cookie，权限以 Server 为准；不在 JS 持久化凭据，不记录秘密；默认路由保护；身份/仓库切换隔离数据，异常不盲目重试关键写入。
6. 正常国际化资源均由数据库维护，前端只使用稳定 Message Key 和参数；新增 Key 同步 SQL；不写独立业务静态字典或硬编码文案；最小应急反馈例外明确。数值/日期展示与传输分离，Snowflake ID/Decimal String 精度不得丢失。
7. 风险驱动验证，选择性单元/组件测试，核心真实闭环与视觉检查优先；不设覆盖率目标，不重复验证框架行为；执行结果真实，阶段记录简短。

**Server 规则**

1. 保持模块化单体与现有边界、Java 类型中文 Javadoc、构造注入、统一异常处理及分页契约。复用 EverHaven Framework，未经批准不得改其公共 API 或另造协议；OpenAPI 与实际 JSON 一致。
2. 保持业务拒绝 HTTP 200 + 稳定 Result.code，解析/绑定/系统及安全失败按实际 HTTP 语义；统一字段错误、冲突与请求关联。后端最终负责过滤、分页、排序、校验、权限、数据范围、事务、精度及关键业务幂等。
3. 本地认证会话、安全 Cookie、CSRF、撤销、一次性 refresh 原子消费、真实 RBAC；所有接口默认拒绝，显式批准公开资源；菜单配置不能承担最终安全授权。服务端不因 Web Cookie 假定所有客户端相同。
4. 复用 Framework I18n 与事务 SPI，数据库正常文案唯一权威、提交后失效、合理缓存及回退；Preferences 独立维护，配置继承与合法性由后端保证。
5. 所有 DB 变更提供 SQL，本轮增量尽可能合并一份，保留历史、已有用户数据和译文，不引入 Flyway，不擅自执行生产变更；验证真实 PostgreSQL，明确恢复策略。
6. 只测试真实风险，保留现有有效测试；权限/并发/事务/数据一致性不能以 Mock 替代；安全、日志和审计满足实际生产排查。未经批准不改变模块边界、领域规则或技术选型。

**共同执行规则**

- 业务驱动、最小必要抽象、成熟开源优先。遵守当前任务范围，不随意增加架构设施、依赖、文件、文档、测试和重构；不自行决定 PDA、商业授权或 Framework 改造。
- 以实际源码、官方文档/许可与验证证据为依据。保留用户变更，不擅自提交、推送、部署或执行破坏性操作。
- Token 成本控制：必要范围读取、复用已有结果、开发时定向验证、阶段验收运行必要完整检查、输出失败摘要、记录一次关键决策；不反复审计同一方案，不输出巨量日志或流水账文档。
- 交付必须如实报告实际修改、已执行/失败/未执行验证、阻塞风险；不得把建议、模拟、源码存在或计划当已验收。

## 13. 分阶段实施与最终交付

### 13.1 阶段依赖

```mermaid
flowchart TD
    A[0 约束与基线] --> B[1 FSD 与技术基线]
    B --> C[2 前后端公共契约]
    C --> D[3 认证 权限 菜单]
    C --> E[4 国际化 用户偏好]
    B --> F[5 Design System 与组件集成]
    C --> F
    D --> G[6 真实业务闭环]
    E --> G
    F --> G
    G --> H[7 生产交付与最终验收]
```

3/4/5 在公共契约稳定后可并行，前提是明确文件修改边界及初始化/权限/I18n 接口依赖；不能为了并行造成冲突或重复修改 Shared。质量门禁、SQL 及安全验证从相关阶段同步实施，不全部拖到阶段 7。

### 13.2 实施矩阵（以可验证成果为准）

| 阶段 | 实施内容 | 验收与停止条件 |
|---|---|---|
| 0 工程约束/基线 | 当前工作区与已有 AGENTS、精确依赖/运行环境、现有构建与必要测试、任务清单 | 不修改业务；记录可复现基线、已有故障与缺失环境；若私有构件无法获取等重大阻塞，说明后停止相关阶段 |
| 1 FSD/基线 | Core/Modules 迁移、Steiger、TS/包管理/工程命令、Query 装配 | 原功能和视觉行为保留，构建/静态检查通过；FSD 正反依赖验证；无无关重构 |
| 2 公共契约 | OpenAPI 实际 JSON、生成类型、Axios header/取消/错误/会话基础、后端分页、字段错误、精度、Request ID | 真实 API 契约及分页一致；错误语义、空值、ID/Decimal 不失真；生成检查可执行；需要 Framework 变更先批准 |
| 3 Auth/RBAC/Menu | Refresh Cookie、CSRF、续登/退出/跨标签页、上下文、权限、动态菜单、默认路由保护、启动状态 | 真实登录/退出、刷新重载、并发/账号切换、撤权、异常及 Cookie/CSRF 验证；旧会话不污染新会话 |
| 4 I18n/Preferences | 公开目录/bootstrap、完整 Bundle、Framework 装配/缓存/ETag、占位符、独立配置接口/个人设置、SQL | 数据库修改即时或按约定刷新生效、长文本/多语言、回退、事务失效、偏好继承/跨设备恢复、资源失败处理 |
| 5 Design/UI | Token 统一、主题密度、组件契约、Vxe/TanStack Form/Zod、ReferenceSelect/DecimalInput、第三方文案 | 所选依赖真实兼容、免费核心许可确认；代表页面布局整齐、键盘可用、无重复引擎/状态；服务端分页和字段错误可联通 |
| 6 业务参考 | 登录/退出、个人设置、语言/译文管理、UOM Category 真实闭环 | 真实后端 CRUD、分页/筛选/权限/冲突、语言切换、表单失败保留；截图与实际操作证据。UOM Category 是参考实现，不变成 CRUD 框架 |
| 7 生产与最终验收 | CI、必要测试、安全检查、Nginx/部署、基础可观测、合并增量 SQL、启动/恢复说明、最终验收 | 构建可运行、必要真实集成/E2E、SQL 真实验证、上线安全及恢复方案；如未具备环境，明确未验收项，不能假定上线完成 |

阶段内自主实施；阶段完成记录验收结果后再决定后续推进。对于已确认且没有阻塞的普通实现不逐类询问。任何范围扩大、商业授权、关键安全机制偏离、Framework 公共契约变更、重大数据模型冲突或不可逆操作必须暂停相关改造并提交证据/方案，等待用户确认。

### 13.3 基础工程完成后随业务建设

主数据（物料、单位换算、仓库、库位）→ 真实仓库数据权限与上下文 → 库存与库存流水 → 入出库、移库、盘点、冻结/解冻等实际业务。此顺序为衔接参考，真实领域模型以用户业务需求为准，不在本轮自动实施。明细编辑首个真实单据、库存幂等/状态/并发、条码、导入导出、打印、个性化表格与 Storybook 按需进入对应业务。PDA 独立规划。基础工程不应无限延伸。

### 13.4 每阶段唯一简洁记录模板

```text
阶段：
完成内容（实际变更路径与行为）：
关键设计决策（仅新增或有差异）：
验证结果（命令/真实场景、通过/失败/未执行）：
阻塞与风险（含环境限制、已知缺陷）：
是否满足验收条件：
下一阶段前置条件：
```

无需每类、每组件生成记录，不为阶段记录另造管理系统。测试日志、截图等只保留必要证据；不把大段重复代码或完整终端日志写入报告。

### 13.5 最终交付清单

- [ ] Web / Server 完整可运行源码，当前范围内现有业务均可用。
- [ ] `web/AGENTS.md` 与增量完善的 `../../../server/AGENTS.md`。
- [ ] 可复现 OpenAPI 契约与生成类型、实际响应一致性验证。
- [ ] 本轮 PostgreSQL 增量 SQL（尽量合并一份，说明前置/执行/恢复，不引入 Flyway）。
- [ ] 可执行 CI Workflow、必要质量门禁及真实验证记录。
- [ ] Nginx 与必要部署配置，安全和健康检查，启动及恢复说明。
- [ ] 简洁架构/开发说明，真实业务页面操作与视觉验收证据。
- [ ] 最终报告：实际完成、未完成/未验证、风险与后续业务衔接。

**最终验收判断：** 新增一个真实业务功能时，不需要再重新处理认证、权限、分页、表格、表单、国际化、API 类型和通用视觉规范；开发重点回到领域模型、业务规则、数据可靠性和用户体验。不是以代码行数、依赖数量、测试覆盖率或目录完整性评价成果。

---

## 附录：决策状态与实施前需要核实的事项

| 项目 | 状态 |
|---|---|
| FSD 2.1 Pages First、开源优先、PC Web、Vxe Table、TanStack Form、数据库 I18n、Cookie 认证、独立用户偏好、合并 SQL、风险驱动测试、阶段路线 | 用户已确认，不重新论证 |
| TanStack Table、VeeValidate、PDA 作业端 Vue 实现、Touch 密度、Flyway、过量单元测试 | 已替换/排除，不执行 |
| Springdoc/Steiger/Vxe/TanStack Form 具体版本、第三方免费能力与文案覆盖、Web Locks 浏览器兼容 | 需实施时根据实际依赖与官方资料验证 |
| API 路径、字段结构、Token 前缀、脚本路径、测试分辨率与容量 | 建议值/示意，不等于既有实现；依据实际情况调整并记录 |
| Framework SNAPSHOT 与源码一致性、运行时 Bundle 与缓存竞态、Vxe 与 Form 单一数据源集成、Cookie CSRF/退出/跨标签页并发 | 高风险集成验收项，尚未执行 |
| 审计与本报告 | 静态阅读和方案整合；未修改仓库、未执行测试或部署，不声称生产就绪 |
