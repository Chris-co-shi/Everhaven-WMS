# WMS 安全上线与运维

适用于本地账号、JWT 与 PostgreSQL 会话。先通过数据库发布流程按版本应用 `V20261209_03` 至 `V20261209_08`，然后发布应用和客户端。迁移文件位于 [系统模块](../wms-system/src/main/resources/db/migration) 与 [主数据模块](../wms-masterdata/src/main/resources/db/migration)。

部署前备份、确认当前维护人员的角色授权，以及预发布环境的账号开通与退出流程。升级旧国际化表时先停旧版本写入。`V20261209_07` 将旧自然键关联回填成数字 ID，保留语言、消息、译文及其关联，再移除冗余的旧关联列。已迁移到数字主键的三表由 JPA 继续校验。检测到部分升级时会停止，需先核对目标库的实际结构。

## 部署凭据与维护权限

- 从环境或秘密管理工具注入 `POSTGRES_USERNAME`、`POSTGRES_PASSWORD` 和 `WMS_JWT_SECRET`。数据库账号、密码缺失或为空会阻止启动。曾使用旧默认数据库密码的环境应在切换连接后轮换。轮换当前 JWT 签名密钥会使原访问令牌失效。
- 在 HTTPS 入口后验证客户端地址的信任链，以及数据库运行账号仅拥有所需权限。应用用 Servlet 提供的来源地址做限速与审计。仓库共用网络时，按实际出口容量调节来源限额。
- `SYSTEM_ADMIN` 初始具备 `i18n:locale:write`、`i18n:message:write`、`masterdata:uom-category:write`。需要维护的人员通过角色管理分配这些权限，撤权后的下一次请求以数据库中的新权限为准。

## 首位管理员开通与恢复

在部署终端为一次性进程注入 `WMS_BOOTSTRAP_ADMIN_USERNAME`、`WMS_BOOTSTRAP_ADMIN_DISPLAY_NAME`、`WMS_BOOTSTRAP_ADMIN_TEMPORARY_PASSWORD` 与上述应用配置。使用尚未登记的具名账号和满足现有密码要求的随机临时密码。运行应用包，命令行仅传模式开关。

```bash
java -jar wms-bootstrap/target/wms-bootstrap-1.0.0.jar \
  --spring.main.web-application-type=none --wms.auth.provision-admin=true
```

若仍有可登录或能完成首次改密的管理员，命令将拒绝开通。账号、角色授予和审计随同一事务提交。开通后，将临时凭据安全交给对应人员。在 `POST /auth/password/complete` 提交 `username`、`temporaryPassword`、`newPassword`，然后用新密码登录并确认管理员权限。结束后清除部署环境中的临时秘密。恢复操作使用同一流程，已有账号由恢复后的管理员按需检查和停用。

正常的 Web 进程使用认证和授权接口。管理端新增账号和重置密码产生临时凭据。初次登录和重置后先改密，再登录。过期的临时密码由管理员重新发放。

## 续登与退出

1. 登录响应同时返回 `accessToken` 和 `refreshToken`。业务请求通过 `Authorization: Bearer …` 使用访问令牌。
2. 调用 `POST /auth/refresh`，在 JSON 中提交 `refreshToken`，使用该路由的无 Bearer 请求方式。成功后同时替换两种凭据。客户端应把同一会话的刷新合并成单个请求。
3. 刷新凭据只消费一次。确认重放会撤销该会话。响应丢失或返回 401 时，客户端清除原凭据并重新登录。
4. 正常退出调用 `POST /auth/logout`，携带仍有效的访问令牌。令牌已过期而会话仍有效时，先刷新，再用新访问令牌退出。退出成功后清除两种凭据。

Postman 集合提供登录、改密、刷新和退出请求。实际浏览器客户端的凭据存储方案需在发布前联测。若引入浏览器自动携带的 Cookie，发布计划需覆盖相应 CSRF 防护。

## 配置与审计

| 环境变量 | 默认值 | 用途 |
|---|---|---|
| `WMS_AUTH_ACCESS_TOKEN_MINUTES` | 15 | 访问令牌期限，刷新时受会话绝对到期约束 |
| `WMS_AUTH_SESSION_HOURS` | 8 | 登录会话的绝对期限 |
| `WMS_AUTH_TEMPORARY_PASSWORD_MINUTES` | 1440 | 临时密码可用于首次改密的期限 |
| `WMS_AUTH_LOGIN_SOURCE_MAX` | 100 | 同一来源在窗口内的认证请求上限 |
| `WMS_AUTH_LOGIN_ACCOUNT_MAX` | 10 | 同一账号在窗口内的失败或进行中认证上限 |
| `WMS_AUTH_LOGIN_WINDOW_SECONDS` | 300 | 认证限流窗口 |
| `WMS_AUTH_CLEANUP_GRACE_HOURS` | 24 | 会话到期后保留宽限 |
| `WMS_AUTH_CLEANUP_BATCH_SIZE` | 500 | 每轮清理批次 |
| `WMS_AUTH_CLEANUP_DELAY_MS` | 60000 | 每轮清理结束到下轮的间隔 |

申请 `auth:audit:read` 后，可使用 `POST /auth/admin/login-history/page` 和 `POST /auth/admin/authorization-history/page`。后者支持 `actorId`、`from`、`to` 筛选。角色更新事件包含 `permissionsAdded` 与 `permissionsRemoved`。管理写操作的拒绝和成功操作可通过 requestId 与日志关联。

会话清理也清除对应的刷新摘要。登录和授权事件保留在独立审计表。归档期限、访问授权和恢复责任由部署环境确定，至少覆盖两个月回查场景。发布验收时记录 HTTPS、代理地址、管理员恢复、数据库备份读回、依赖扫描与登录异常告警的实际结果。
