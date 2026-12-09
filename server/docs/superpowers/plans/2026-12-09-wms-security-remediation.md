# EverHaven WMS 安全修复计划

> 2026-12-09 · 实施提案。后续按任务执行，每项独立验收。实施时使用 `superpowers:executing-plans`。

**目标**　修复已开放接口的权限缺口，完善账号与会话生命周期，使上线前的安全能力有可重复的验收证据。

**技术路线**　沿用 Spring Security、本地 JWT、PostgreSQL 会话和现有全局 RBAC。认证和审计由 `wms-system` 管理，过滤链与部署配置由 `wms-bootstrap` 装配。数据库结构变化走增量 Flyway 迁移。组织和部门稳定后再设计仓库数据范围，菜单与 Redis 排入后续业务迭代。

**依据**　[WMS 安全审核报告](../../security-review-2026-12-09.md)

| 阶段 | 任务 | 完成标志 |
|---|---|---|
| 先收紧当前暴露面 | 1. 业务写权限，2. 部署凭据 | 普通账号无法使用维护接口，部署凭据缺失时启动失败 |
| 真实用户试运行前 | 3. 登录保护，4. 临时密码与管理员恢复，5. 续登 | 可以安全开通账号并连续作业，异常或撤销后能及时结束会话 |
| 正式上线前 | 6. 审计回查与会话清理，部署验收 | 清理后的历史有查询证据，部署安全配置可复核 |

## 1. 为现有业务写操作补上权限

**范围**　`LocaleManagementController`、`I18nManagementController`、`UomCategoryController`、现有全局权限目录、`SecurityConfig` 和 `LocalAuthIntegrationTest`。以下权限码为建议，沿用现有数据库授权。

| 建议权限 | 涵盖操作 |
|---|---|
| `i18n:locale:write` | 语言新增、更新、删除 |
| `i18n:message:write` | 消息创建、更新、译文保存 |
| `masterdata:uom-category:write` | 分类保存、删除 |

- [ ] 通过增量迁移登记上述 3 个已开放资源的维护权限，配置内置管理员权限。复用动态角色授予给业务人员。迁移执行前准备现有合法维护人员的授权清单，切换后抽测权限。
- [ ] 给 8 个写映射接入现有 `AuthGlobalAuthorization`。其余读接口按现有登录要求登记。翻译重复检查与分类分页虽使用 POST，登记为读操作。
- [ ] 为 7 个 Controller 建立接口策略清单。通过映射检查确保每个入口声明公开、仅登录或具体权限。新增未分类业务接口应被拒绝或在合并前由检查拦截，避免继续隐式开放。
- [ ] 验收同一组写入口在匿名、无权、授权、撤权后分别表现为 401、403、业务成功、403。拒绝时服务未被调用。至少选一个国际化写入口和一个主数据写入口验证实际持久化及拒绝后数据未变。

## 2. 删除数据库默认凭据并验证部署

**范围**　`wms-bootstrap/src/main/resources/application.yml`、现有部署环境配置及其登录入口。

- [ ] 由部署环境显式提供数据库账号和密码，移除仓库中的默认值，确认所有部署入口已完成配置切换。实际使用过仓库默认密码的环境须轮换该密码，以应用连接成功和旧凭据失效为验收。
- [ ] 在隔离环境验证缺少任一必要凭据时应用启动失败，注入后可启动。实际部署验证 HTTPS、数据库运行账号的权限、代理后的真实来源 IP，以及 JWT 密钥注入和轮换安排。直接替换现有单密钥会使旧 JWT 失效，发布须安排重新登录或另行确认平滑过渡方案。

## 3. 在密码校验之前限制登录频率

**范围**　`AuthController`、`AuthLoginService`、`AuthSessionService`、登录来源配置，以及部署入口或 PostgreSQL 中的限流状态。

- [ ] 对来源请求做限速，对规范化账号设置失败窗口与限时退避。阈值、窗口、退避时间均可配置，按仓库共用网络的实际容量调节。复用现有网关能力。多实例共享计数，无可用能力时采用 PostgreSQL。
- [ ] 在密码计算和账号行锁前完成超限判定。网关限速可以使用 429。账号层拒绝沿用统一凭据错误，响应不暴露账号是否存在。保留聚合的超限观测，避免将每次拦截写成一条长期审计记录。
- [ ] 验收超限请求未进入密码校验，窗口结束后可恢复，其他账号能登录，账号规范化一致，多实例共用状态符合配置。任务 4 新增的凭据入口纳入同一来源限速与密码尝试保护。

## 4. 打通临时密码、首位管理员与恢复

**范围**　`AuthAccountAdminController`、`AuthAccountService`、`AuthUserDetailsService`、`AuthController`、凭据实体及管理操作文档。

- [ ] 先提供受限改密入口，建议 `POST /auth/password/complete`。用户只可用自己的临时凭据完成一次改密。方案优先复用已保存的密码哈希、短期限和 `must_change_password` 状态。改密事务锁定账号，成功后更新密码、清除标记、撤销旧会话并写入审计。业务令牌由随后正常登录签发。
- [ ] 受限入口通过测试后，将新建和管理员重置切换为临时密码。现有账号继续使用原密码，直到触发重置。客户端或 Postman 同步改密流程。验收改密前无法取得业务令牌、临时密码过期或消费后失效、并发提交最多成功一次、停用账号无法完成改密、原有会话被撤销。
- [ ] 定义首位管理员和恢复的受控入口，建议采用部署侧的一次性运维操作。独立注入秘密，将具名账号、受保护角色授予及审计一并提交。重复运行不得悄悄覆盖现有凭据。对空库开通与没有可用管理员的环境分别演练，验证恢复后临时凭据不可复用。切换生产前确认开发默认账户或密码无法用于生产。

## 5. 在 PostgreSQL 会话有效期内续登

**范围**　`AuthController`、`AuthLoginResponse`、`AuthSessionService`、`AuthSessionRepository`、`AuthSessionPolicy`、会话增量迁移和客户端登录流程。

- [ ] 保留现有可配置默认值，访问令牌 15 分钟、会话最长 8 小时。新增 `POST /auth/refresh`。建议使用绑定会话的随机刷新凭据，数据库只保存摘要。首次登录下发，后续成功刷新原子消费旧凭据并下发新凭据。刷新沿用原会话 ID，访问令牌期限以会话绝对到期时间为上限。
- [ ] 服务端通过锁或条件更新保证一个刷新凭据只能消费一次，并核对账号和会话状态。建议对确认已消费的凭据重放撤销该会话，并持久化撤销结果后再返回认证失败。客户端同一会话只发起一个刷新请求。若刷新响应丢失，该策略可能要求重新登录。浏览器若使用自动携带的 Cookie，发布前同步验证 HTTPS、Cookie 属性与刷新／退出的 CSRF 防护。
- [ ] 保留当前退出接口，联测有有效访问令牌的退出，以及访问令牌已过期时的退出流程。后者可以让客户端先刷新再立即退出，或由退出入口单独验证刷新凭据并撤销原会话。客户端部署前选择一种契约并固定验收。
- [ ] 验收访问令牌过期但会话有效时可续登。覆盖并发刷新、凭据重放、退出、停用、重置密码和绝对到期。部署前创建的会话可使用原 JWT 至到期，之后重新登录以获得刷新凭据。

## 6. 落实审计明细与保留

**范围**　`AuthRoleService`、`AuthAuditEventEntity`、`AuthAuditEventRepository`、现有审计管理入口和会话清理任务。

- [ ] 在角色更新事务中记录权限增删及操作者、目标、时间、requestId。仅为需要追查的管理拒绝追加独立审计，并约定写入失败时产生可告警信号。审计字段排除口令、令牌等秘密。
- [ ] 为已失效会话定义清理宽限和分批任务。登录及授权审计单独设保留期，由业务确定期限与归档责任人，至少覆盖两个月的回查场景。配置审计读取权限并验证归档可读。
- [ ] 验收按具名账号、日期和权限变更查询历史。再次执行清理仍能查询两个月前某天的登录和授权变更。验证业务回滚时无虚假成功事件，受保护的拒绝事件能独立留存。

## 发布与验证

- [ ] 每项独立评审和验证。增量迁移分别在空库和已有数据副本上运行，部署前备份并核实恢复步骤。回滚时保护已收紧的写入口，在受影响入口仍受控的前提下切回旧版本。改密入口须早于临时密码策略，客户端须与续登契约共同验收。
- [ ] 使用隔离 PostgreSQL 运行已有和新增用例。设置 `WMS_AUTH_TEST_JDBC_URL`、`WMS_AUTH_TEST_JDBC_USER`、`WMS_AUTH_TEST_JDBC_PASSWORD` 后执行下方命令。验收要求认证集成测试实际执行，零失败、零错误、零跳过。上次审核的 26 项通过作为基线。
- [ ] 上线前复核部署记录，包括 HTTPS、代理信任、数据库和 JWT 密钥、管理员恢复演练、登录异常告警、备份恢复和发布依赖扫描。实际客户端走通开通、改密、授权、续登、退出及历史回查。

```bash
JDK_JAVAC_OPTIONS=-proc:full mvn -B -ntp -pl wms-bootstrap -am -Dmaven.compiler.fork=true clean test
```

实施时需要确认三项业务参数：哪些人员可维护三组资源，仓库客户端采用何种刷新凭据传递与退出方式，以及审计留存多久。任务 1 可先以现有管理员作为维护权限的初始持有者，随后通过角色页面动态授权。

## 本地实施记录

使用隔离 PostgreSQL 完成安全改造验证。执行 `JDK_JAVAC_OPTIONS=-proc:full mvn -B -ntp -o -pl wms-bootstrap -am -Dmaven.compiler.fork=true clean package`，34 项测试通过，零跳过。完整应用包以仓库迁移创建的数据库运行，确认语言、消息、计量单位分类可授权写入，撤权后同一 JWT 的维护操作被拒绝。真实 HTTP 验证了访问令牌自然到期后的续登、并发刷新重放撤销和退出。另验证了数据库漏配、管理员重复开通拒绝、旧国际化数据升级及会话清理后的两个月历史查询。

国际化仓储的旧表名与实体映射发生过偏差，在落库联调中出现 500。本轮改用 `i18n_locale`，并新增 `V20261209_07`、`V20261209_08`，让库结构与当前应用一致。测试确认旧译文和关联保留，已切换到数字主键的国际化结构可继续应用该迁移。

Postman 集合的 JSON、脚本语法和新增请求配置已核验。对本地发布包中 79 个公开 Maven 依赖坐标查询 OSV，该次查询无通告匹配。生产侧仍需验证 HTTPS、代理来源、实际凭据与权限、客户端令牌存储、告警和备份恢复。审计记录目前持续留存，正式归档周期和恢复演练由目标部署环境确定。[OSV 查询接口](https://google.github.io/osv.dev/post-v1-querybatch/) · [部署与运维说明](../../security-operations.md)

### 变更文件

- 修改 `wms-bootstrap` 的 `SecurityConfig.java`、`WmsExceptionHandler.java`、`application.yml`、`LocalAuthIntegrationTest.java`、`AuthSessionServiceTest.java`。
- 修改 `wms-system` 的 `AuthController.java`、`AuthAccountAdminController.java`、`AuthLoginResponse.java`、`AuthAuditEventEntity.java`、`AuthUserCredentialEntity.java`、`AuthUserEntity.java`、`AuthAuditEventRepository.java`、`AuthSessionRepository.java`、`AuthAccountService.java`、`AuthLoginAuditService.java`、`AuthLoginService.java`、`AuthRoleService.java`、`AuthSessionService.java`、`AuthUserDetailsService.java`、`LocaleRepository.java`、`I18nMessageRepository.java`、`I18nTranslationRepository.java` 和 `WMS-Auth.postman_collection.json`。
- 新增 `wms-bootstrap` 的 `AdminAccessDeniedHandler.java`、`AdministratorProvisioningConfig.java`、`AuthCleanupSchedule.java`、`DatabaseCredentialConfig.java`、`DatabaseCredentialConfigTest.java`。
- 新增 `wms-system` 的 `AuthAdministratorProvisioning.java`、`AuthLoginLimit.java`、`AuthLoginRateExceeded.java`、`AuthRefreshCredentials.java`、`AuthSecurityAuditService.java`、`AuthSessionCleanup.java`、`AuthSecurityAuditModels.java`、`AuthAuthorizationHistoryController.java` 和 `V20261209_03` 至 `V20261209_07`。
- 新增 `wms-masterdata` 的 `V20261209_08__create_uom_category.sql` 和服务端运维文档 `docs/security-operations.md`。本轮删除文件 0 个。
