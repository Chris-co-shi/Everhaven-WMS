# EverHaven WMS 前端

```sh
pnpm install --frozen-lockfile
pnpm dev
pnpm build
```

`pnpm build` 依次运行 ESLint、Prettier、TypeScript 检查和 Vite 生产构建。生产部署需将前端路由回退到 `index.html`，以支持直接访问 `/system`。

## 样式与布局

- 沿用 MOM Web 的 B2 视觉基线。浅灰画布、白色内容面板、青色主操作，控件、面板和浮层使用 12、20、24px 圆角。保留 MOM Token 命名，方便继续移植共享样式。
- `src/core/design/` 按原始值、语义、组件分层定义 Token，`theme.css` 映射 Tailwind 4。默认亮色，支持暗色与跟随系统，偏好保存在当前浏览器。
- `src/core/layout/` 管理浅色侧栏、顶部工具栏和主内容。宽屏支持记忆折叠，中等宽度自动收为图标栏，窄屏使用 Reka UI 导航抽屉。
- `src/core/ui/` 共享组件及本地底层原语统一使用 `EverHaven*`，与封装组件同名的原语使用 `Primitive` 后缀。管理页通过 `src/core/ui/management/` 复用标题、列表容器、搜索、分页和弹窗，页面继续负责字段、操作和请求。

## System 模块

`/system` 提供语言管理和消息译文管理入口。管理接口需要 WMS 登录。开发代理默认转发到 `http://127.0.0.1:1900`，可通过 `.env.local` 中的 `WMS_API_TARGET` 调整。

[国际化设计与接口报告](docs/internationalization.md)

## 登录

`/sign-in` 使用从 MOM 移植的独立双栏布局，窄屏改为单列。Pinia 管理当前标签页会话，通过现有 WMS Axios 客户端登录、临时改密和退出。
