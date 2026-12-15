---
name: frontend-engineering
description: Design or implement Vue/TypeScript web architecture, components, composables, state, browser interactions, networking, performance and enterprise UX; skip mechanical copy edits and unrelated backend work.
---

# 前端工程

遵循 web/AGENTS.md、既有 Design System 与已批准业务。以真实操作任务、状态正确性、职责清晰及可维护为目标。

## 设计判断

- 从用户任务、数据流、交互状态及失败路径出发。页面负责组织；业务组件封装独立领域交互；Composable 封装有意义的状态/副作用；基础 UI 不依赖领域 API。优先使用现有组件；同一 slice 的独立职责、变化点或理解成本足以成为拆分理由，不以跨页复用或行数为唯一标准。跨 slice 提取以真实复用和稳定契约为依据。避免万能 CRUD、无意义小组件、过深透传、提前建设空层。
- Vue/TS：以明确 props/emits/slots、公共 API 和类型约束表达边界，正确使用响应式、computed、watch 与生命周期。JS 事件循环、Promise、集合/Map/Set、计算复杂度按实际负载选择；不要用 any 或类型断言掩盖问题。
- 区分服务端状态、客户端全局状态、页面状态、表单草稿及派生状态；一个权威来源，避免复制缓存、表单与选择对象导致不同步。查询键包含必要身份/作用域/分页参数；按实际影响失效，后端负责分页。编辑冲突保留草稿并显式比较/确认版本。
- 网络与异步：定义加载、空、失败、重试、取消、迟到结果、成功、版本冲突及未知写入结果。用 AbortSignal、请求序列/身份、必要的 single flight 等防竞争；请求取消不证明服务端未提交。写入以原请求快照或权威回执反馈，不能用后来修改的草稿冒充成功；禁止盲目重试。共享恢复机制统一语义但保留领域表单差异。卸载、身份/权限/父级切换清理资源并隔离缓存。
- 浏览器：DOM/CSSOM、布局/绘制、事件、内存/监听器/计时器、长任务、Worker；按实测瓶颈选择节流、防抖、虚拟化、懒加载、分块/缓存。不要把大规模后端筛选迁到浏览器。离线、IndexedDB、实时通信按已确认需求设计同步与恢复；不擅自引入。
- 安全与体验：服务端最终授权、XSS/CSRF/CSP、凭据/会话隔离、供应链及许可证遵循现有规则；考虑操作员键盘、扫码、焦点、无障碍语义、密度、语言、数值格式与一致反馈。复用 Design System，不重复构建 UI 基础设施；复杂交互优先真实流程验证。

## 验证与产出

按风险验证类型、领域函数/Composable、组件行为、请求竞争、编辑/权限/异常恢复及真实浏览器场景。公共组件已有效验证的组合不在每页机械重复；特殊新交互补验。检查实际调用方和 API 契约；实现满足交互及工程目标后停止，不为组件数量拆分。

## 按需参考（历史审查样本）

- [EverHavenDataTable](https://github.com/Chris-co-shi/Everhaven-WMS/blob/b691b5701282e91fb6a8196a48ec09469cc5a95b487c2ebd99b670c5306b6324/web/src/shared/ui/data-table/EverHavenDataTable.vue#L6-L49)：受控分页、slots、统一 loading/error/empty/retry，不承担业务查询或权限。
- [EverHavenReferenceSelect](https://github.com/Chris-co-shi/Everhaven-WMS/blob/b691b5701282e91fb6a8196a48ec09469cc5a95b487c2ebd99b670c5306b6324/web/src/shared/ui/EverHavenReferenceSelect.vue#L15-L49) 与 [异步实现](https://github.com/Chris-co-shi/Everhaven-WMS/blob/b691b5701282e91fb6a8196a48ec09469cc5a95b487c2ebd99b670c5306b6324/web/src/shared/ui/EverHavenReferenceSelect.vue#L74-L212)：注入 search/resolve、取消及序列号、分页去重、作用域清理；非整组件无缺陷证明。核对当前基线，不机械复制。
- 反例：[UnitEditor](https://github.com/Chris-co-shi/Everhaven-WMS/blob/b691b5701282e91fb6a8196a48ec09469cc5a95b487c2ebd99b670c5306b6324/web/src/pages/uom-categories/UnitEditor.vue#L30-L119) 与 [CategoryEditor](https://github.com/Chris-co-shi/Everhaven-WMS/blob/b691b5701282e91fb6a8196a48ec09469cc5a95b487c2ebd99b670c5306b6324/web/src/pages/uom-categories/CategoryEditor.vue#L22-L114) 分别维护冲突/回执恢复，行为不一致；应抽取实际共同状态，反馈以原提交为准。该反例为候选版本静态审查，运行时风险尚需实测，不直接改变冻结范围。
