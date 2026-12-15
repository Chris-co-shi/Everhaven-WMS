# WMS 服务端工程约束

继承根 AGENTS.md；设计与实现能力按需使用 backend-engineering。实施目标以当前已批准契约为准；已冻结 Web 阶段验收仍参考 [原实施任务书](../web/docs/architecture/EverHaven-WMS-Web-Implementation-Report.md)，不作为所有新业务的默认流程。

## 契约、异常与分页

- 保持模块化单体、既有模块边界、构造注入、命名和包结构；复用 Framework Result、分页、RequestCorrelation。Controller 负责路由、参数转换、成功响应；统一 @RestControllerAdvice 位于 wms-bootstrap。
- 业务拒绝使用实现 com.everhaven.core.error.ErrorCode 的枚举、WmsException，经 WmsExceptionHandler 返回 HTTP 200，客户端读 Result.code/message。模块负责业务校验；持久化/提交异常直接传播，统一入口识别 Spring 数据访问异常、事务失败及 SQLSTATE。
- 已识别持久化冲突返回 HTTP 200：DATA_DUPLICATE_KEY、DATA_REFERENCE_CONFLICT、DATA_VALUE_TOO_LONG、DATA_VERSION_CONFLICT；未知持久化错误记录原异常，HTTP 500 INTERNAL_SERVER_ERROR 通用文案。JSON 解析、绑定、服务端及安全异常采用实际 HTTP 语义；同 Advice 每个异常类型/媒体类型唯一映射。OpenAPI 与实际 JSON 一致，字段错误和版本冲突契约稳定。
- Controller 绑定 Core PageQuery<T> 并包装响应；PageQuery 校验，应用服务限定查询上限并转换 JPA 分页，非法分页统一 HTTP 400；优先 Pageable、Page.map 保留元数据。
- 服务端最终负责过滤、排序、分页、校验、权限、数据范围、事务、精度和关键写入幂等。

## 架构门禁（原约束保留）

- ARCH-01 模块方向：业务模块不得反向依赖 Bootstrap；Common 不依赖其他 WMS 模块；API 不依赖业务实现。业务间新增依赖须有真实用例及明确边界，不锁死合理 API 调用。
- ARCH-02 依赖归属：Common 不直接或通过父 POM 引入 Web/JPA Starter、Framework I18n 或 PostgreSQL Driver；Hibernate Core SPI 可保留。PostgreSQL Driver 仅在 Bootstrap 声明 runtime。
- ARCH-03 业务持久化：统一 Spring Data JPA/Hibernate，普通 CRUD 使用 Repository 和受管实体；特殊原子操作、查询、锁、批量/集合更新允许 JPA Native Query，说明事务及并发理由。禁止生产业务代码 JDBC CRUD；唯一 JDBC 例外为 wms-bootstrap 的 i18n/SpringI18nUnitOfWork.java 使用 JdbcTemplate/ConnectionCallback 调用 Connection::getTransactionIsolation 读取当前连接事务隔离级别，不得增加业务查询。测试可用 JDBC 做真实数据库断言，运维 SQL 独立管理。
- ARCH-04 Entity 封装：实际 JPA Entity 禁用 Lombok Setter/Data 自动公共修改入口；主键、版本、创建审计禁止公共 setter。构造与受控业务状态操作；Version 依据实际并发模型，不强制关联/只读实体使用。
- ARCH-05 DTO 边界：Entity 不依赖 HTTP DTO 或内部枚举，Service 显式转业务值/内部模型；无需每 Entity 建平行领域对象。
- ARCH-06 聚合及事务：I18nMessageEntity Immutable 只读、无 Version；消息聚合 CAS 为版本权威。I18nMessageRepository、I18nTranslationRepository 只暴露必要能力，不继承通用 CRUD/JPA Repository。聚合写命令仅由 JpaI18nManagementStore 在工作单元内调用；SpringI18nUnitOfWork 仅装配、事务和通知，不绕 Store。保留锁、Flush、投影及提交后通知；所有应用配置默认关闭 OSIV，Service 在事务内转 DTO。

## 安全、数据与维护

- Auth 统一管理认证、会话、账号、角色、权限、菜单；默认拒绝，公开入口须批准。保留本地认证会话、真实 RBAC、撤销、一次性刷新凭据原子消费；按客户端选认证方式，Web Cookie 安全属性与 CSRF；菜单不承担最终授权。
- Framework I18n/事务 SPI：数据库正常文案权威，提交后失效资源，明确缓存及回退；Preferences 独立维护，后端校验并计算继承。
- Flyway SQL 由所属模块维护、版本全局唯一；已执行迁移不修改，增量版本保留既有数据/译文，真实 PostgreSQL 验证与恢复策略；生产迁移须批准。
- JPA Auditing 维护通用元数据，授权、消费、撤销等事件显式记录操作人/时间；不补造 SYSTEM 身份或审计列。日志/审计可关联请求、不泄露凭据。
- 本次新增及修改范围：每个具名 Java 类型（含接口、枚举、注解、record、内部类型）中文 Javadoc，说明职责和调用边界；对外 record 说明组件，复杂操作说明事务、并发、状态等约束；显式 import，不全仓重排。
- 保留有效测试，权限、并发、事务及数据一致性须真实边界证据。执行根规则指定架构检查；CI 在 Maven 前执行自测及实际检查。脚本仅覆盖直接 POM 声明、有限 Java 形态及明确 OSIV 配置，不能证明完整 AST、运行时依赖及安全；动态调用、别名、间接依赖及复杂事务仍需审查、Maven、真实 PostgreSQL/HTTP 回归。新增门禁例外须批准并更新原因、范围和验证，禁止静默扩大白名单。
