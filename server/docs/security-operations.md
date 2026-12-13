# WMS 安全上线与运维

适用于本地账号、JWT 与 PostgreSQL 会话。生产初始化、全量迁移顺序与升级步骤见 [生产交付与恢复](production-delivery.md)。迁移文件位于 [系统模块](../wms-system/src/main/resources/db/migration) 与 [主数据模块](../wms-masterdata/src/main/resources/db/migration)。

阶段 3 按顺序应用 `V20261210_01` 和 `V20261210_02`，已执行 `V20261210_01` 的库继续应用 `V20261210_02`。每个脚本在独立事务内执行。审计增量保留存量菜单的配置和版本，用迁移时刻及 `SYSTEM` 填充历史审计字段。应用写入菜单后由 JPA 记录实际操作者。升级前备份，执行中失败回滚当前事务，已提交的数据库升级按备份恢复。

`V20261210_01` 自带事务，保证 `ON COMMIT DROP` 临时表在整次迁移期间可读。图形客户端在同一个查询控制台运行整个文件。从仓库根目录使用 `psql` 时，连接参数由当前环境提供，执行前确认目标数据库及 schema。

```bash
psql -X -v ON_ERROR_STOP=1 \
  -f server/wms-system/src/main/resources/db/migration/V20261210_01__system_navigation.sql
```

旧版脚本若曾以自动提交逐句执行并报 `42P01`，先核对报错前已提交的菜单、权限和授权，再用修复后的文件从头重跑。脚本按业务键补齐缺失的种子数据，已有配置由冲突处理保留。

部署前备份、确认当前维护人员的角色授权，以及预发布环境的账号开通与退出流程。升级旧国际化表时先停旧版本写入。`V20261209_07` 将旧自然键关联回填成数字 ID，保留语言、消息、译文及其关联，再移除冗余的旧关联列。已迁移到数字主键的三表由 JPA 继续校验。检测到部分升级时会停止，需先核对目标库的实际结构。

## 部署凭据与维护权限

- 从环境或秘密管理工具注入 `POSTGRES_USERNAME`、`POSTGRES_PASSWORD` 和 `WMS_JWT_SECRET`。数据库账号、密码缺失或为空会阻止启动。曾使用旧默认数据库密码的环境应在切换连接后轮换。轮换当前 JWT 签名密钥会使原访问令牌失效。
- 在 HTTPS 入口后验证客户端地址的信任链，以及数据库运行账号仅拥有所需权限。应用用 Servlet 提供的来源地址做限速与审计。仓库共用网络时，按实际出口容量调节来源限额。
- `SYSTEM_ADMIN` 初始具备 `i18n:locale:write`、`i18n:message:write`、`masterdata:uom-category:write`。需要维护的人员通过角色管理分配这些权限，撤权后的下一次请求以数据库中的新权限为准。

## 首位管理员开通与恢复

在部署终端为一次性进程注入 `WMS_BOOTSTRAP_ADMIN_USERNAME`、`WMS_BOOTSTRAP_ADMIN_DISPLAY_NAME`、`WMS_BOOTSTRAP_ADMIN_TEMPORARY_PASSWORD` 与上述应用配置。使用尚未登记的具名账号和满足现有密码要求的随机临时密码。运行应用包，命令行仅传模式开关。

```bash
java -jar server/wms-bootstrap/target/wms-bootstrap-1.0.0.jar \
  --spring.main.web-application-type=none --wms.auth.provision-admin=true
```

若仍有可登录或能完成首次改密的管理员，命令将拒绝开通。账号、角色授予和审计随同一事务提交。开通后，将临时凭据安全交给对应人员。在 `POST /auth/password/complete` 提交 `username`、`temporaryPassword`、`newPassword`，然后用新密码登录并确认管理员权限。结束后清除部署环境中的临时秘密。恢复操作使用同一流程，已有账号由恢复后的管理员按需检查和停用。

账号和角色管理写入须保留最后一个有效管理入口。有效管理员须启用、完成首次改密，并在同一账号下通过有效全局角色拥有账号查询与维护、角色查询与创建、角色编辑与授权权限。各角色的权限可以在该账号下合并。正常退出、会话到期和撤销会话不影响管理资格。账号、凭据及角色变更与终端开通共享 PostgreSQL 锁顺序，事务拒绝时保留原账号、会话和成功审计状态。

终端开通也保护尚未过期、持有内置角色的待改密管理员。遗失这份临时凭据且没有其他可用管理员时，现有受控开通须等凭据到期后才能重试。具备完整管理职责且仍持有有效 `SYSTEM_ADMIN` 的管理员，可以通过 `PUT /auth/admin/users/{userId}/roles/{roleId}` 将内置角色授予另一名已启用并完成首次改密的具名用户。授权生效后，新管理员获得该内置角色当前的全部权限，包括人员、角色授权和其他已配置的系统管理动作。操作前可通过角色详情确认权限集合。同一条件下可用 `DELETE` 撤销已有关系，包括清理已停用账号的残留授权。授予、撤销及对内置管理员账号的启停和密码重置，在管理写锁内复核操作者权限。内置角色的定义和权限仍遵循部署侧管理边界。

[SYS-S1.1 工程任务](https://app.notion.com/p/434cd4dc1e9081b3afc2db02c20a97a7)于 2026-12-13 裁定上述口径。当前完整管理职责对应账号查询、建户与资料维护、密码重置、启停，以及角色查询、创建、编辑和授权。S1.2 增量 SQL 保留旧角色的实际有效动作。

正常的 Web 进程使用认证和授权接口。管理端新增账号和重置密码产生临时凭据。初次登录和重置后先改密，再登录。过期的临时密码由管理员重新发放。

## 管理员撤销用户会话

指定撤销按目标账号和会话 ID 确认；全撤与登录使用同一个账号行锁。全撤提交操作原因及命令 UUID，未知结果优先按原命令核对。成功审计与撤销同事务提交，重试不会撤销新建立的合法会话。管理员查询登录记录时，来源地址按网段脱敏。

技术菜单管理已退役。旧表和关联为历史证据，运行时导航根据已发布的产品能力和实时授权生成。[SYS-S1 本地验收](system-s1-acceptance.md)

## 续登与退出

1. 生产环境通过 HTTPS 同源 `/api` 代理。浏览器对 `POST /auth/login`、`/auth/refresh`、`/auth/logout` 发送 `X-WMS-CSRF: 1`；这些 Cookie 入口禁止跨源访问，代理不得开放跨源预检。业务 API 仅接受 Bearer 认证。
2. 登录和刷新返回短期 `accessToken`、`tokenType`、`expiresIn`，页面只在内存保留访问令牌。服务端用 `Set-Cookie` 写入 `WMS_REFRESH`，设置 HttpOnly、Secure、SameSite=Strict、Path=/api/auth。开发机以 HTTP 调试时须同时启用 `local` profile 和 `WMS_AUTH_COOKIE_SECURE=false`。直接请求后端时按外部访问路径设置 `WMS_AUTH_COOKIE_PATH=/auth`。
3. 刷新不传请求体，浏览器自动带 Cookie。新凭据的 Max-Age 使用原会话剩余时间，刷新无法延长绝对期限。服务端发现旧凭据重放会撤销整个会话。标签页内与标签页间均需串行化刷新；响应丢失时须重新登录。
4. 退出不传请求体，即使 Access 已过期也通过 Cookie 撤销原会话并清除 Cookie。已知的撤销凭据重复退出仍成功；缺失或未知凭据会返回 401。刷新遇到无效凭据也返回 401 并清除 Cookie。服务器错误或网络中断时，客户端先隔离旧身份，向用户说明撤销结果未知。浏览器带旧 Cookie 登录另一个账号时，在成功登录的同一事务内撤销旧会话。
5. `GET /auth/me` 使用 Bearer 查询当前身份、有效角色与权限。业务操作仍由服务端逐次鉴权。停用账号、重置密码或撤销会话后，新业务请求将收到 401；撤去角色后，对应受限操作返回 403。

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
