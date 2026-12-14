# EverHaven WMS

## 启动服务端

先准备 PostgreSQL 数据库并配置数据库连接、WMS 节点 ID 和 JWT 密钥。启动 `wms-bootstrap` 后，Flyway 会创建目标 schema（连接角色有相应权限时），按版本初始化系统与主数据，随后 Hibernate 校验表结构。再次启动只执行尚未应用的版本。

首次切换到 Flyway 时使用空 schema。开发环境可设置 `POSTGRES_SCHEMA=wms_dev`，该值会进入默认 JDBC URL。若自行指定 `POSTGRES_URL`，其中的 `currentSchema` 必须与 `POSTGRES_SCHEMA` 一致。两处默认均为 `wms`。

首次启动时，系统模块的 Flyway `V1` 直接写入固定管理员 `admin`、初始密码哈希及 `SYSTEM_ADMIN` 角色关系。本地开发初始化后可使用 `admin / admin` 登录。

- [服务端发布与数据库迁移](server/docs/production-delivery.md#postgresql-初始化和升级)
