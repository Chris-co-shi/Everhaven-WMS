# WMS Web 工程约束

继承根 AGENTS.md；设计与实现按需使用 frontend-engineering。当前已批准需求为实施依据；已冻结 Web 阶段验收保留 [原实施任务书](docs/architecture/EverHaven-WMS-Web-Implementation-Report.md)。

- 现有技术栈、FSD 2.1 Pages First：高层依赖低层，同层 Slice 隔离，通过 Public API 引用；禁止循环、跨 Slice 深层导入及预建空层。Slice 内按职责拆分；跨 Slice 业务能力实际复用后再提取。
- Vue Query 管理服务端状态、Pinia 管理客户端全局状态、TanStack Form 管理草稿；一份数据一个权威来源。后端分页。API 类型来自真实 OpenAPI，禁止手改生成文件或用 any 掩盖契约。
- 优先 Reka UI、Vxe Table、TanStack Form、现有 EverHaven UI；按当前需求轻量适配，遵守许可证，商业插件须批准。
- 操作员任务优先，减少步骤和重复输入，统一对齐、间距、高度、字体、表格及反馈；以真实页面交互验证代表性主题、密度、语言、窗口、键盘。
- Access Token 仅内存；Refresh Token 为 HttpOnly、Secure Cookie。默认需认证，服务端最终授权；不持久化 JS 可读凭据、不记录秘密。身份、会话、仓库切换隔离请求和缓存；关键写入异常禁止盲目重试。
- 正常国际化资源以数据库为准，稳定 Message Key/参数，新增 Key 同步 SQL；本地文案仅最小应急。展示与传输分离，Snowflake ID、Decimal String 保留精度。
- 按风险选验证层，保留有效测试，优先真实业务闭环与视觉检查；不机械重复已有效验证的组合。
