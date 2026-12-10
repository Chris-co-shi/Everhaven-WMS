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
- 数据库变更交付可审计 SQL，本轮增量尽量合并。保留历史脚本、已有用户数据和译文。验证真实 PostgreSQL，明确恢复策略。禁止引入 Flyway 或未经批准执行生产 SQL。
- 按风险验证，保留现有有效测试。权限、并发、事务和数据一致性需要真实边界证据。日志和审计可关联请求且避免泄露凭据。
- 保留用户现有变更，限定当前阶段范围，简明记录实测结果、失败与阻塞。模块边界、领域规则、技术选型、商业授权及范围扩大须先确认。未经批准不得提交、推送、部署或执行破坏性操作。
