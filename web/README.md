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

[实施记录](docs/architecture/web-foundation-progress.md)

## 样式与布局

- 沿用 MOM Web 的 B2 视觉基线。浅灰画布、白色内容面板、青色主操作，控件、面板和浮层使用 12、20、24px 圆角。保留 MOM Token 命名，方便继续移植共享样式。
- `src/shared/styles/` 按原始值、语义、组件分层定义 Token，`theme.css` 映射 Tailwind 4。默认亮色，支持暗色与跟随系统，偏好保存在当前浏览器。
- `src/app/layouts/` 管理浅色侧栏、顶部工具栏和主内容。宽屏支持记忆折叠，中等宽度自动收为图标栏，窄屏使用 Reka UI 导航抽屉。
- `src/shared/ui/` 共享组件及本地底层原语统一使用 `EverHaven*`，与封装组件同名的原语使用 `Primitive` 后缀。管理页通过 `src/shared/ui/management/` 复用标题、列表容器、搜索、分页和弹窗，页面继续负责字段、操作和请求。

## System 模块

`/system` 提供语言管理和消息译文管理入口。管理接口需要 WMS 登录。开发代理默认转发到 `http://127.0.0.1:1900`，可通过 `.env.local` 中的 `WMS_API_TARGET` 调整。

[国际化设计与接口报告](docs/internationalization.md)

## 登录

`/sign-in` 使用从 MOM 移植的独立双栏布局，窄屏改为单列。Pinia 管理当前标签页会话，通过现有 WMS Axios 客户端登录、临时改密和退出。
