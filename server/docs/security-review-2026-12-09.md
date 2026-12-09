# EverHaven WMS 安全审核报告

2026-12-09 · WMS 服务端当前工作树（基准提交 `0403d8c`，含本地修改）

**WMS 已具备本地认证、可撤销会话和管理端基础 RBAC。当前版本适合继续业务开发，尚未达到面向真实用户上线的安全验收条件。** 优先处理已开放的业务写接口和部署凭据。随后补上登录保护、强制改密和用户已要求的续登。组织、菜单和 Redis 可以按原路线后置。

## 已实现并有证据的能力

| 能力 | 实际行为与证据 |
|---|---|
| 本地登录与令牌验证 | Spring Security 负责口令认证。密码使用带盐、带算法版本的 PBKDF2。WMS 自签并验证 HS256 JWT，要求到期时间、正确的签发方与受众，以及能匹配到有效会话和启用账号的用户 ID、会话 ID。[密码编码](../wms-bootstrap/src/main/java/com/everhaven/wms/config/WmsConfig.java#L81) · [过滤链与验签](../wms-bootstrap/src/main/java/com/everhaven/wms/config/SecurityConfig.java#L43) · [声明验证](../wms-system/src/main/java/com/everhaven/wms/system/auth/service/AuthSessionService.java#L108) |
| 在线状态与撤销 | 每次登录创建独立的 PostgreSQL 会话。退出只撤销本次会话，停用账号和重置密码撤销该账号的有效会话。登录成功事件与会话同事务提交，记录成功事件失败会回滚会话。[会话查询与撤销](../wms-system/src/main/java/com/everhaven/wms/system/auth/repository/AuthSessionRepository.java#L18) · [账号维护](../wms-system/src/main/java/com/everhaven/wms/system/auth/service/AuthAccountService.java#L83) · [回滚测试](../wms-bootstrap/src/test/java/com/everhaven/wms/config/LocalAuthIntegrationTest.java#L793) |
| 管理端全局 RBAC | 账号管理、角色及权限目录、角色授予和登录审计查询都有服务端权限校验。授权查询核对账号、角色状态和作用域。已发 JWT 的用户在后续请求中即受撤权约束。系统管理角色和受保护权限受 API 转授限制。[授权查询](../wms-system/src/main/java/com/everhaven/wms/system/auth/repository/AuthGlobalPermissionRepository.java#L13) · [角色授予约束](../wms-system/src/main/java/com/everhaven/wms/system/auth/service/AuthRoleService.java#L123) · [撤权回归](../wms-bootstrap/src/test/java/com/everhaven/wms/config/LocalAuthIntegrationTest.java#L373) |
| 当前身份与追溯 | WMS 从认证后的身份取得 userId 和 sessionId，角色 JPA 审计复用同一来源。请求在认证前获得服务端生成的 requestId。登录历史可按用户、登录名、时间及结果查询，删除会话后仍可查。[当前用户](../wms-system/src/main/java/com/everhaven/wms/system/auth/service/JwtCurrentUser.java#L17) · [JPA 审计](../wms-bootstrap/src/main/java/com/everhaven/wms/audit/JpaAuditConfig.java#L19) · [历史查询](../wms-system/src/main/java/com/everhaven/wms/system/auth/service/AuthLoginAuditService.java#L49) |

## 发现与验收条件

### 1. 高优先级 · 三组业务接口的写操作只要求登录

当前服务端 7 个业务及认证 Controller 共暴露 33 个映射。账号、角色和登录历史管理共 16 个，逐项标明了权限。其余包括 2 个登录／退出入口，以及 15 个国际化和计量单位分类入口。后面这 15 个由 `anyRequest().authenticated()` 兜底，其中 8 个会改变数据。

| 业务资源 | 仅凭登录即可进入的写操作 |
|---|---|
| 语言 | 新增、更新、删除。[语言管理](../wms-system/src/main/java/com/everhaven/wms/system/i18n/controller/LocaleManagementController.java#L47) |
| 消息和译文 | 创建消息、更新消息、保存译文。翻译重复检查虽然采用 POST，但属于查询。[消息管理](../wms-system/src/main/java/com/everhaven/wms/system/i18n/controller/I18nManagementController.java#L55) |
| 计量单位分类 | 新增或修改、删除。分类直接参与主数据维护。[分类管理](../wms-masterdata/src/main/java/com/everhaven/wms/masterdata/controller/UomCategoryController.java#L35) |

这是当前访问策略。语言新增已有回归测试证明，未授角色的账号能进入服务并作为操作者被记录。该测试替换了语言服务，证明的是授权边界，语言表的真实写入不在该用例覆盖范围内。另两组依据源码核对。[过滤链](../wms-bootstrap/src/main/java/com/everhaven/wms/config/SecurityConfig.java#L48) · [语言写入测试](../wms-bootstrap/src/test/java/com/everhaven/wms/config/LocalAuthIntegrationTest.java#L705)

**处理与验收**　仅为准备开放的资源定义动作权限，角色由管理员动态配置。尚未确定授权策略的写操作先对普通账号关闭。已登录无权者返回 403 且业务数据未变，有权者可以完成操作，撤权后同一令牌再次操作返回 403。读权限按实际用途确定，例如前台读取展示译文和后台维护译文可分别授权。后续新接口应显式声明公开、仅登录或所需权限，避免遗漏自动放行。[Spring Security 请求授权](https://docs.spring.io/spring-security/reference/servlet/authorization/authorize-http-requests.html) · [ERPNext 角色与文档操作权限](https://docs.frappe.io/erpnext/role-based-permissions)

### 2. 高优先级 · 数据库有密码默认值，首位管理员缺少可核验的生产交付流程

受版本控制的应用配置为数据库连接和密码提供了默认值。漏配凭据时，应用会尝试用默认配置连接。JWT 签名密钥已要求从配置注入并检查长度。认证迁移初始化了系统管理角色和权限，本次未发现生产首位管理员的一次性开通或恢复流程。Postman 集合里的管理员密码变量为空。此前约定的本地 `admin/admin` 是否存在于任何实际环境，本次没有登录或查询验证。[数据源配置](../wms-bootstrap/src/main/resources/application.yml#L15) · [JWT 密钥装配](../wms-bootstrap/src/main/java/com/everhaven/wms/config/SecurityConfig.java#L63) · [管理角色迁移](../wms-system/src/main/resources/db/migration/V20261207_03__create_auth_admin_rbac_and_audit.sql#L112)

**处理与验收**　部署环境必须显式提供数据库凭据，缺失时启动失败。若任何环境曾复用仓库默认密码，应在数据库端轮换。首位管理员通过一次性秘密开通，建立具名管理账号后撤销临时凭据，并具备可审计的恢复途径。部署验收还应确认外部入口强制 HTTPS、运行账号只拥有所需数据库权限，以及反向代理后记录的来源 IP 是否符合审计要求。当前登录审计读取 Servlet 的 remoteAddr。[登录来源采集](../wms-system/src/main/java/com/everhaven/wms/system/auth/controller/AuthController.java#L44) · [Keycloak 临时管理员与恢复](https://www.keycloak.org/server/bootstrap-admin-recovery)

### 3. 高优先级 · 密码登录缺少可见的频率约束

登录失败会留下审计事件。应用未见按账号或来源的失败窗口、退避或限速。已存在账号的认证在数据库行锁期间进行密码哈希校验，反复失败会消耗密码计算资源并占用数据库连接。实际网关是否另有限流、系统可承受的负载均未验证。[登录编排](../wms-system/src/main/java/com/everhaven/wms/system/auth/service/AuthLoginService.java#L19) · [账号锁](../wms-system/src/main/java/com/everhaven/wms/system/auth/repository/AuthUserRepository.java#L44) · [密码计算](../wms-bootstrap/src/main/java/com/everhaven/wms/config/WmsConfig.java#L81)

**处理与验收**　在昂贵的密码校验前限制来源请求，并为同一账号配置失败窗口和短时退避。可复用现有网关或 PostgreSQL，多实例部署须共享相应的计数状态。验收覆盖超限、等待后恢复、其他账号正常登录，且失败响应保持一致。仓库多人可能共用出口 IP，需要分别配置来源和账号阈值。[Keycloak 登录失败保护](https://www.keycloak.org/docs/latest/server_admin/index.html#password-guess-brute-force-attacks)

### 4. 高优先级 · 管理员设置的密码可直接执行业务，强制改密缺少完成入口

建号把 `mustChangePassword` 设为 false，管理端重置密码也固定传 false。若通过其他途径设为 true，登录会拒绝签发业务令牌，但用户没有能够自行完成这次改密的接口。首次发密和重置后，管理员知悉的密码可持续用于业务登录。[建号](../wms-system/src/main/java/com/everhaven/wms/system/auth/entity/AuthUserEntity.java#L59) · [重置入口](../wms-system/src/main/java/com/everhaven/wms/system/auth/controller/AuthAccountAdminController.java#L77) · [登录判断](../wms-system/src/main/java/com/everhaven/wms/system/auth/service/AuthUserDetailsService.java#L45)

**处理与验收**　管理员发临时凭据后，用户须在受限流程中设置自己的密码。改密前不能使用业务接口，成功后临时凭据失效，原登录会话被撤销。保留现有统一登录失败响应。另需防止唯一可用管理员被停用后无人接管，可采用已演练的受控恢复流程；若选择在应用内保护最后一个管理员，还应覆盖并发停用。[账号停用](../wms-system/src/main/java/com/everhaven/wms/system/auth/service/AuthAccountService.java#L83) · [Keycloak Required Actions](https://www.keycloak.org/docs/latest/server_admin/index.html#con-required-actions_server_administration_guide)

### 5. 本版本功能缺口 · 服务端会话有效期间不能续登

访问令牌和会话的默认期限分别是 15 分钟和 8 小时，两者均可配置。登录响应只有访问令牌，认证 Controller 只提供登录和退出。访问令牌失效后，剩余的会话时间本身不能帮助客户端换发令牌，重新输入密码会新建一条会话。[期限配置](../wms-bootstrap/src/main/resources/application.yml#L39) · [登录响应](../wms-system/src/main/java/com/everhaven/wms/system/auth/service/AuthSessionService.java#L71) · [认证入口](../wms-system/src/main/java/com/everhaven/wms/system/auth/controller/AuthController.java#L27)

**处理与验收**　沿用现有 JWT 和 PostgreSQL 会话。若采用刷新凭据，建议使用绑定该会话的高熵随机凭据，服务端仅保存摘要。刷新时原子轮换，新的访问令牌到期时间受会话绝对期限约束。验收覆盖访问令牌过期但会话有效、重复或并发刷新、退出、停用、重置密码以及会话绝对到期。若浏览器用自动携带的 Cookie 保存刷新凭据，刷新与退出路径须一并设计 CSRF 防护。该功能直接对应整班连续作业需求。[Spring Authorization Server 令牌期限与刷新凭据轮换](https://docs.spring.io/spring-authorization-server/reference/api/java/org/springframework/security/oauth2/server/authorization/settings/TokenSettings.Builder.html)

### 6. 运营阶段 · 登录历史能回查，权限变更明细和保留策略还需补齐

登录历史已保存登录名快照、时间、结果、来源和 requestId，且独立于会话。账号可共用时，记录能识别账号或会话，具体自然人归属依赖具名账号管理。角色更新只记 `ROLE_UPDATED` 和角色 ID，无法从该事件还原具体增加、移除了哪些权限。请求日志有 401/403 状态，管理员登录历史查询只涵盖登录、失败和退出。仓库中未找到过期会话的批量清理或审计归档任务。[角色更新事件](../wms-system/src/main/java/com/everhaven/wms/system/auth/service/AuthRoleService.java#L84) · [审计事件字段](../wms-system/src/main/java/com/everhaven/wms/system/auth/entity/AuthAuditEventEntity.java#L68) · [登录历史迁移](../wms-system/src/main/resources/db/migration/V20261209_01__add_auth_login_history.sql#L1) · [访问日志](../wms-bootstrap/src/main/java/com/everhaven/wms/web/RequestCorrelationFilter.java#L35)

**处理与验收**　对授权变更记录操作者、目标和权限差异，给需追查的管理拒绝记录动作与结果。会话按失效时间分批清理，审计按业务追溯窗口单独保留，限制写入、归档和查询权限。以“清理会话后仍可查询两个月前某天的登录与权限变更”为验收场景，归档数据也要验证能读回。[Keycloak 登录与管理事件](https://www.keycloak.org/docs/latest/server_admin/index.html#configuring-auditing-to-track-events)

## 建议实施顺序

1. **下一轮先处理现有暴露面。** 收紧三组业务写入口，移除数据库密码默认值，明确生产管理员开通与恢复。业务权限随功能发布，现阶段只维护已投入使用的权限项。
2. **真实用户试运行前完成账号生命周期。** 接入登录失败保护，打通临时凭据改密和续登，联测撤销与并发。部署时验证 TLS 和密钥管理。现有 HS256 单密钥配置意味着直接换钥会使旧签名令牌失效，应确定是计划内重新登录还是需要新旧密钥过渡。
3. **具备审计追溯要求时落地保留与回查。** 用户提出的两个月是最低验收场景，实际保留期限由业务确定。运维侧另需核验备份恢复、登录异常告警及发布依赖的漏洞扫描结果。
4. **组织模型稳定后再引入数据权限。** 角色及权限表已预留 WAREHOUSE 作用域，当前授予关系和权限查询只处理 GLOBAL。未来先明确用户可访问的仓库，再把范围一致地用于列表、详情及写入。菜单可复用动作权限做展示。Redis 的引入以会话查询的实测负载为依据。管理员若需从公网操作，再结合入口暴露程度评估 MFA。[当前授予约束](../wms-system/src/main/resources/db/migration/V20261207_03__create_auth_admin_rbac_and_audit.sql#L58) · [ERPNext 用户数据范围](https://docs.frappe.io/erpnext/user-permissions)

## 本次验证与边界

- 从当前工作树检查全部 7 个 Controller、过滤链、JWT 和 PostgreSQL 会话校验、管理端授权、认证迁移、审计写入、配置及相关测试。报告中的 33 个映射按 Controller 方法统计，分类保存的新增和修改共享同一映射。
- 在隔离 PostgreSQL 上设置测试连接后，执行 `JDK_JAVAC_OPTIONS=-proc:full mvn -B -ntp -o -pl wms-bootstrap -am -Dmaven.compiler.fork=true clean test`。**26 项通过，0 失败，0 错误，0 跳过**。其中认证集成测试 19 项、当前用户测试 5 项、会话服务测试 2 项。覆盖真实过滤链、JPA、撤销、动态撤权、失败审计事务和当前身份。隔离实例已停止。
- 集成测试使用认证专用 Spring 装配和真实认证表，部分国际化依赖使用替身。生产数据库中的账号与权限、线上网关和浏览器凭据存储、完整业务表落库、第三方依赖 CVE 均未验证。本次只新增审核报告，应用源码、运行配置及业务数据库均未修改。
