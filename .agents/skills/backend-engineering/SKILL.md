---
name: backend-engineering
description: Design or implement backend software, Java/Spring/JPA, domain logic, algorithms, relational and other data stores, concurrency, integration and reliability; skip purely mechanical edits and unrelated frontend work.
---

# 后端工程

按已批准业务契约自主设计；适用 server/AGENTS.md 是强制约束。复杂度来自实际问题，不强制使用 DDD、模式、分层或新中间件。

## 设计判断

- 先定位不变量、变化点、调用方、数据规模、事务及失败模式。普通 CRUD 保持简单；有独立规则、计算或状态时，考虑领域行为、值对象、组合、策略或状态转换等，按维护收益取舍。用封装保护不变量，不用通用 setter 或平行模型掩盖职责。应用服务协调用例、事务和集成；纯计算尽量独立可测。先找已有可复用能力，允许在范围内引入更合适的成熟方法。
- Java：以类型语义、不可变性、集合/数据结构、并发可见性与资源生命周期为依据，考虑时间/空间复杂度、溢出、数值精度、边界及空值；避免浮点承担精确数量，不用无界加载、全量排序、逐条远程调用替代必要查询/批处理。根据规模和访问路径选择算法，复杂优化须有依据。
- Spring/JPA/Hibernate：检查事务代理及传播、隔离、实体生命周期、dirty checking、flush 时点、版本、锁、fetch 策略、N+1、分页与 SQL；应用内规则与数据库最终约束互补。只为真实必要的锁、原子更新或特殊查询选择 Native Query；不得降低现有持久化约束。
- 关系数据：从概念对象、身份、基数、生命周期、历史到逻辑/物理表；明确 PK/FK/UNIQUE/CHECK、空值、精度、默认值、删除及纠错，按实际依赖考虑范式或有依据反范式。按过滤/连接/排序/写入频率设计索引，评估选择性及成本，必要时真实 PostgreSQL EXPLAIN ANALYZE；检查 MVCC、锁序、死锁、事务隔离、WAL/Vacuum、连接池及迁移/恢复。不能用应用查重代替并发唯一约束；跨记录不变量设计事务/锁而非假定单行 CHECK 足够。
- 其他存储：针对访问模式、事务、持久性、一致性、运维与成本比较 KV/缓存、文档、搜索、图、时序、分析和对象存储；现有 PostgreSQL 优先。明确权威数据源、缓存失效、丢失/重放、多存储一致性；不为技术展示引入数据库、中间件或分布式架构。
- 系统集成：围绕真实 ERP/MES/AGV/PDA/HTTP/事件/文件接口定义边界、版本、授权、超时、退避、取消、幂等键及负载冲突、顺序、重复、失败恢复与对账。按问题考虑适配器、Outbox/CDC 等，不假定消息天然 exactly-once。安全默认拒绝、审计可追溯，日志/指标按关键失败及性能瓶颈设计。

## 验证与产出

选择高价值测试：纯规则/算法边界和性质、真实 PostgreSQL 约束与并发、事务回滚/幂等、实际 HTTP 契约、性能瓶颈实测。检查受影响调用方；不以 mock 或覆盖率替代真实边界。实现及适用验证后停止，无需另写模式或算法报告；重要设计原因留下必要注释或既有决策记录。

## 按需参考（历史审查样本，非当前主干保证）

- [精确单位换算](https://github.com/Chris-co-shi/Everhaven-WMS/blob/b691b5701282e91fb6a8196a48ec09469cc5a95b487c2ebd99b670c5306b6324/server/wms-masterdata/src/main/java/com/everhaven/wms/masterdata/service/UomService.java#L187-L214)：BigInteger/GCD 与 BigDecimal 禁止舍入、快照；仅同维度固定比例。数学核心可借鉴，避免把计算、SQL 和 DTO 混成长期复用服务。
- [目录约束](https://github.com/Chris-co-shi/Everhaven-WMS/blob/b691b5701282e91fb6a8196a48ec09469cc5a95b487c2ebd99b670c5306b6324/server/wms-masterdata/src/main/resources/db/migration/masterdata/V8__uom_catalog.sql#L15-L41)：外键、CHECK、表达式和部分唯一；索引仍依实际查询验证。
- [命令日志](https://github.com/Chris-co-shi/Everhaven-WMS/blob/b691b5701282e91fb6a8196a48ec09469cc5a95b487c2ebd99b670c5306b6324/server/wms-masterdata/src/main/java/com/everhaven/wms/masterdata/service/UomJournal.java#L63-L99) 与 [回执约束](https://github.com/Chris-co-shi/Everhaven-WMS/blob/b691b5701282e91fb6a8196a48ec09469cc5a95b487c2ebd99b670c5306b6324/server/wms-masterdata/src/main/resources/db/migration/masterdata/V11__uom_change_history.sql#L1-L20)：事务锁、原子成功回执、负载校验；外层已有事务时须核对传播与失败补记，不直接泛化。样本为 MD-S1 未合并候选，先核对当前基线及适用边界，不能当作批准新业务规则。
