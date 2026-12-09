# WMS Web 工程约定

实施目标和阶段验收以[实施任务书](docs/architecture/EverHaven-WMS-Web-Implementation-Report.md)为准。改造随对应阶段落地。

- 使用已确认技术栈和 FSD 2.1 Pages First。依赖从高层指向低层，同层 Slice 隔离，通过 Public API 引用。禁止循环、跨 Slice 深层导入和预建空层。存在实际复用后再提取业务能力。
- Vue Query 管理服务端数据，Pinia 管理客户端全局状态，TanStack Form 管理草稿。同一份数据只保留一个权威来源。分页由后端完成。API 使用真实 OpenAPI 生成类型，禁止手改生成文件或用 `any` 掩盖契约问题。
- 优先复用 Reka UI、Vxe Table、TanStack Form 和现有 EverHaven UI。仅为当前需求做轻量适配，遵守许可证，商业插件须经批准。
- 以操作员任务为中心。减少步骤与重复输入，统一对齐、间距、高度、字体、表格和状态反馈。以真实页面交互检查代表性的主题、密度、语言、窗口和键盘操作。
- Access Token 仅留内存，Refresh Token 使用 HttpOnly、Secure Cookie。路由默认需认证，授权以服务端为准。禁止持久化 JS 可读凭据或记录秘密。身份、会话和仓库切换须隔离请求与缓存，关键写入异常不得盲目重试。
- 数据库维护正常国际化资源，前端以稳定 Message Key 和参数访问，新增 Key 同步交付 SQL。只允许最小应急反馈使用本地文案。展示与传输分离，Snowflake ID 和 Decimal String 保留精度。
- 按风险选择验证层，保留有效测试，优先真实业务闭环和视觉检查。避免低价值测试与重复验证。每阶段如实记录改动、验证结果、未验证项和阻塞。
- 保留用户现有变更，按当前阶段限定读取和修改范围。重大架构、Framework 公共契约、商业授权、PDA 或范围扩大须先确认。未经批准不得提交、推送、部署或执行破坏性操作。
