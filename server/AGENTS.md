# WMS 服务端异常处理

- HTTP 异常映射集中在 `wms-bootstrap` 的 `@RestControllerAdvice`。Controller 负责路由、参数转换和成功响应。
- 所有 WMS 业务拒绝均以实现 `com.everhaven.core.error.ErrorCode` 的枚举定义错误码，通过 `WmsException` 交给统一的 `WmsExceptionHandler` 返回 HTTP `200`。客户端使用 `Result.code` 判断业务结果，使用 `Result.message` 展示文案。
- 模块负责业务校验，持久化异常直接传播至统一异常入口。Spring 数据访问异常、事务失败及其底层 SQLSTATE 由 `WmsExceptionHandler` 集中识别，包括事务提交时抛出的异常。
- 已识别的持久化冲突通过 HTTP `200` 返回通用错误码：`DATA_DUPLICATE_KEY`、`DATA_REFERENCE_CONFLICT`、`DATA_VALUE_TOO_LONG`、`DATA_VERSION_CONFLICT`。未知持久化错误记录原始异常，通过 HTTP `500` 返回 `INTERNAL_SERVER_ERROR` 和通用文案。
- JSON 解析、参数绑定和服务端异常使用对应的 HTTP 错误状态。注册异常处理时，确保同一 Advice 内每个异常类型及媒体类型只有一个映射。

## 模块与持久化

- Spring Data JPA / Hibernate 是统一的业务持久化技术。普通 CRUD 使用 JPA Repository 和受管实体，禁止新增独立的 JdbcTemplate CRUD 实现。
- 特殊查询、数据库锁及批量操作可以使用 JPA Native Query。突破现有持久化技术边界前须取得批准。
- 新功能遵循所在模块现有的命名、包结构、事务、审计、异常及持久化规范。Auth 统一管理认证、会话、账号、角色、权限及菜单。统一规范只约束本次新增和修改范围。

## Java 类型注释

- 每个具名 Java 类型都要有中文 Javadoc，包括类、接口、枚举、注解、record 和内部类型。说明类型的用途、职责和调用边界，按需记录关键约束。
- 对外使用的 record 说明各组件含义。复杂操作的注释优先说明事务、并发、状态变化等调用方需要知道的行为。

## 分页

- Controller 将分页请求体绑定为 Core 的 `PageQuery<T>` 并包装响应。`PageQuery` 负责参数校验，应用服务提供查询上限并转换 JPA 分页参数和结果。统一异常入口将非法分页参数映射为 HTTP `400`。
- JPA 查询优先使用 Repository 的 `Pageable` 分页入口，以 `Page.map` 转换记录并保留分页元数据。

## 前后端协同与交付

实施目标和阶段验收以[实施任务书](../web/docs/architecture/EverHaven-WMS-Web-Implementation-Report.md)为准。

- 保持模块化单体、既有模块边界和构造注入。复用 Framework 的 Result、分页和 RequestCorrelation。OpenAPI 与实际 JSON 保持一致，字段错误与版本冲突使用稳定契约。Framework 公共 API 或协议改动须先批准。
- 后端最终负责过滤、排序、分页、校验、权限、数据范围、事务、精度和关键写入幂等。安全失败按实际 HTTP 语义响应。
- 接口默认拒绝，公开入口须显式批准。保留本地认证会话、真实 RBAC、撤销和一次性刷新凭据的原子消费。Web Cookie 配套安全属性和 CSRF 防护，按客户端选用认证方式，菜单不承担最终授权。
- 复用 Framework I18n 与事务 SPI。数据库是正常文案的权威来源，提交后再失效资源，明确缓存与回退。Preferences 独立维护，后端校验配置并计算继承。
- 数据库变更使用 Flyway 版本化 SQL，脚本由所属模块维护，版本号全局唯一。已执行的迁移保留原样，后续变更新增版本并保留已有用户数据和译文。验证真实 PostgreSQL，明确恢复策略。生产迁移须经批准。
- 按风险验证，保留现有有效测试。权限、并发、事务和数据一致性需要真实边界证据。日志和审计可关联请求且避免泄露凭据。
- 保留用户现有变更，限定当前阶段范围，简明记录实测结果、失败与阻塞。模块边界、领域规则、技术选型、商业授权及范围扩大须先确认。未经批准不得提交、推送、部署或执行破坏性操作。

## 已确认的架构门禁与 Agent 编码约束

在根目录 AGENTS.md 的公共协作约束基础上，服务端新增和修改必须满足以下规则。先检查设计，再实施，不以通过脚本代替设计审查。

- ARCH-01 模块方向：业务模块不得反向依赖 Bootstrap；Common 不依赖其他 WMS 模块；API 不依赖业务实现。业务间新增依赖须有真实用例和明确边界，不锁死未来合理的 API 调用。
- ARCH-02 依赖归属：Common 不直接或通过父 POM 引入 Web/JPA Starter、Framework I18n 或 PostgreSQL Driver；Hibernate Core SPI 可保留。PostgreSQL Driver 仅在 Bootstrap 声明 runtime。
- ARCH-03 业务持久化：普通 CRUD 使用 Spring Data JPA 和受管实体；特殊原子操作、锁、集合更新允许 JPA Native Query，并说明事务及并发理由。禁止生产业务代码使用 JDBC CRUD。唯一已批准 JDBC 例外为 wms-bootstrap 下 i18n/SpringI18nUnitOfWork.java 中使用 JdbcTemplate/ConnectionCallback 读取当前连接事务隔离级别（Connection::getTransactionIsolation）；不得在该例外内增加业务查询。测试源码可使用 JDBC 做真实数据库断言，运维 SQL 脚本另行管理。
- ARCH-04 Entity 封装：实际 JPA Entity 不使用 Lombok Setter/Data 自动生成公共修改入口；主键、版本、创建审计等持久化状态禁止公共 setter。使用构造方法及受控业务状态操作；是否需要 Version 由实际并发模型决定，不强制关联实体和只读实体使用 Version。
- ARCH-05 DTO 边界：Entity 不引用 HTTP DTO 或其内部枚举，Service 显式转换为业务值或内部模型。无需复制每个 Entity 建立平行领域对象。
- ARCH-06 聚合及事务：I18nMessageEntity 保持 Immutable 只读映射且不使用 Version；消息聚合 CAS 是版本权威。I18nMessageRepository、I18nTranslationRepository 只暴露必要能力，不继承通用 CRUD/JPA Repository。聚合写命令仅由 JpaI18nManagementStore 在工作单元中调用；SpringI18nUnitOfWork 只负责装配、事务和通知，不能绕过 Store。保留锁、Flush、投影读取及提交后通知边界。所有应用配置默认关闭 OSIV，Service 在事务内完成 DTO 转换。
- 审计：已有 JPA Auditing 维护通用元数据，授权、消费、撤销等业务事件显式维护操作人和时间。不擅自补造 SYSTEM 身份或数据库审计列。
- 修改公共接口须按根规则核对跨模块调用方；中文 Javadoc 和显式 import 在本次变更范围内落实，不做无关全仓重排。

本地执行 python3 server/scripts/check-architecture.py；修改门禁时运行 --self-test 验证违规样例。CI 在 Maven 前执行自测及实际仓库检查。脚本仅检查 POM 直接声明、有限 Java 源码形态及明确 OSIV 配置，不是完整 Java AST、运行时依赖或安全边界证明；动态调用、别名、间接依赖和复杂事务正确性仍需人工审查、Maven 和真实 PostgreSQL/HTTP 回归。违规应修复设计，新增例外必须经批准，更新原因、范围与对应验证，不可静默扩大白名单。
