# EverHaven WMS 前端

开发基线为 Node 24.24.0、pnpm 10.33.0。

```sh
pnpm install --frozen-lockfile
pnpm dev
pnpm check
pnpm build
```

`pnpm check` 运行 ESLint、Prettier、TypeScript 和 Steiger。`pnpm build` 生成 Vite 生产产物。生产部署需将前端路由回退到 `index.html`，以支持直接访问 `/system`。

## 工程结构

- `src/app/` 负责入口、路由、布局和全局 Provider。Vue Query 通过入口装配，现有业务请求继续使用原调用链。
- `src/pages/` 按业务页面组织。国际化管理的语言、消息两条路由共用一个 Slice，复用接口和列表交互。
- `src/shared/` 提供 API、认证、国际化、样式和 UI。跨层通过 Public API 导入，Slice 内用相对路径。

[基础工程实施记录](docs/architecture/web-foundation-progress.md) · [U0 视觉试点记录](docs/architecture/ux-u0-visual-pilot.md)

## 样式与布局

- U0 在计量单位分类页试用 Soft Industrial。共享 Token 提供温润青绿、暖灰画布、独立暗色映射，以及 7、10、14px 的控件、容器和弹层圆角。试点候选值待视觉验收。
- `src/shared/styles/` 按原始值、语义、组件分层定义 Token，`theme.css` 映射 Tailwind 4。默认亮色，支持暗色与跟随系统，偏好保存在当前浏览器。
- `src/app/layouts/` 管理随主题变化的侧栏、顶部工具栏和主内容。宽屏支持记忆折叠，中等宽度自动收为图标栏，窄屏使用 Reka UI 导航抽屉。
- `src/shared/ui/` 共享组件及本地底层原语统一使用 `EverHaven*`，与封装组件同名的原语使用 `Primitive` 后缀。管理页通过 `src/shared/ui/management/` 复用标题、列表容器、搜索、分页和弹窗，页面继续负责字段、操作和请求。

## System 模块

`/system` 提供语言管理和消息译文管理入口。管理接口需要 WMS 登录。开发代理默认转发到 `http://127.0.0.1:1900`，可通过 `.env.local` 中的 `WMS_API_TARGET` 调整。

[国际化设计与接口报告](docs/internationalization.md)

## 登录

`/sign-in` 使用从 MOM 移植的独立双栏布局，窄屏改为单列。Pinia 管理当前标签页会话，通过现有 WMS Axios 客户端登录、临时改密和退出。

## 标准业务页面开发

以[计量单位分类](src/pages/uom-categories/UomCategoriesPage.vue)及其[编辑表单](src/pages/uom-categories/CategoryEditor.vue)为起点。

1. 在 `src/pages/<业务>` 建立 Page Slice。用 `index.ts` 导出页面入口，由[应用路由](src/app/router.ts)按路由名加载。请求和业务表单留在 Slice 内，跨层通过 Public API 引用。
2. 参考[分类请求](src/pages/uom-categories/api.ts)用生成的 `Input` 和 `Payload` 绑定 HTTP 方法及路径。契约变化后用真实后端的 `WebContractTest` 导出 OpenAPI，再执行 `pnpm api:generate` 和 `pnpm api:check-live`。Snowflake ID 和 Decimal String 保持字符串。
3. 用 Vue Query 将会话代次、页码、偏好页大小、筛选及排序编入查询键，向请求传递取消信号。后端通过 JPA Pageable 查询，转换成 Framework PageResult。写入成功重新拉取实际页面，当前页超过末页时回到末页。Vxe Table 负责渲染，复用分页和状态反馈组件。
4. 用 TanStack Form 保存草稿，Zod 仅做必要校验和显式转换。提交携带读取时的版本；把 `ApiError.violations` 按字段映射到 `EverHavenFormField`，用 `submitWithFocus` 定位首个错误。写入失败保留输入。版本冲突或写入结果未知时暂停提交，重新读取记录确认状态。数据库约束和事务冲突交给服务端统一处理。
5. 在 Auth 注册后端权限，用真正的权限守住接口。页面用同一权限决定操作入口是否展示。菜单关联已注册路由名；新增文案使用稳定 Message Key 和增量 SQL。参考[系统模块内的分类文案与初始化资源](../server/wms-system/src/main/resources/db/migration/system/V1__initialize_system.sql)，以及[译文管理](src/pages/i18n-management/ui/MessageManagementPage.vue)成功提交后的资源刷新。
6. 分页和界面展示从 Shared Preferences 获取有效偏好。个人覆盖与系统默认通过[偏好页面](src/pages/settings/ui/PreferencesPage.vue)和后端契约处理。会话变化时[应用初始化](src/app/runtime.ts)清理 Query 缓存并重新加载资源，[应用入口](src/app/App.vue)按会话代次重新挂载页面，避免草稿跨账号残留。
7. 在隔离 PostgreSQL 和真实 Spring Boot 上用浏览器操作，按风险覆盖列表、写入、字段错误、版本冲突、无权限账号和语言切换。记录实际 HTTP 结果与截图，最后运行受影响的测试、`pnpm check` 和 `pnpm build`。

生产部署、SQL 升级和恢复见 [交付手册](../server/docs/production-delivery.md)。
