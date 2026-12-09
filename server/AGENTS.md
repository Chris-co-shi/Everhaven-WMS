# WMS 服务端异常处理

- HTTP 异常映射集中在 `wms-bootstrap` 的 `@RestControllerAdvice`。Controller 负责路由、参数转换和成功响应。
- 所有 WMS 业务拒绝均以实现 `com.everhaven.core.error.ErrorCode` 的枚举定义错误码，通过 `WmsException` 交给统一的 `WmsExceptionHandler` 返回 HTTP `200`。客户端使用 `Result.code` 判断业务结果，使用 `Result.message` 展示文案。
- 模块负责业务校验，持久化异常直接传播至统一异常入口。Spring 数据访问异常、事务失败及其底层 SQLSTATE 由 `WmsExceptionHandler` 集中识别，包括事务提交时抛出的异常。
- 已识别的持久化冲突通过 HTTP `200` 返回通用错误码：`DATA_DUPLICATE_KEY`、`DATA_REFERENCE_CONFLICT`、`DATA_VALUE_TOO_LONG`、`DATA_VERSION_CONFLICT`。未知持久化错误记录原始异常，通过 HTTP `500` 返回 `INTERNAL_SERVER_ERROR` 和通用文案。
- JSON 解析、参数绑定和服务端异常使用对应的 HTTP 错误状态。注册异常处理时，确保同一 Advice 内每个异常类型及媒体类型只有一个映射。

## Java 类型注释

- 每个具名 Java 类型都要有中文 Javadoc，包括类、接口、枚举、注解、record 和内部类型。说明类型的用途、职责和调用边界，按需记录关键约束。
- 对外使用的 record 说明各组件含义。复杂操作的注释优先说明事务、并发、状态变化等调用方需要知道的行为。

## 分页

- Controller 将分页请求体绑定为 Core 的 `PageQuery<T>` 并包装响应。`PageQuery` 负责参数校验，应用服务提供查询上限并转换 JPA 分页参数和结果。统一异常入口将非法分页参数映射为 HTTP `400`。
- JPA 查询优先使用 Repository 的 `Pageable` 分页入口，以 `Page.map` 转换记录并保留分页元数据。
