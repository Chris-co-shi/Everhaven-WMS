# SYS-S1 企业安全开通｜工程验收

执行分支为 feat/system-s1-enterprise-onboarding。本地 HEAD 为 36bc0ed，起始 WMS 主干为 0486ffc，Framework 源码为 ba15f89。此处记录工作区版本，待 Chris 提交实际交付版本后关联远端 CI。

## 门禁

| 门禁 | 当前状态 |
| --- | --- |
| G1 | 已确认，六个工作包与 28 个验收单元范围冻结。[迭代契约](https://app.notion.com/p/434cd4dc1e9081b3a052c464e1d518b6) |
| G2 | 已通过。JDK 25.0.1、Maven 3.9.0 从固定源码在两个空仓库构建 Framework，Parent、BOM、Core、I18n 的摘要一致。WMS 消费前后摘要一致。隔离 PostgreSQL 18.7、Nginx 与 Chrome 可用。构件摘要见 [WMS-DEBT-01](https://app.notion.com/p/432cd4dc1e9081e5ba22f599d01383cc)。 |
| G3 | 本地验证见下节。交付版本和对应的远端 CI 待提交后关联。 |
| G4 | 待 Chris 集中产品与体验验收。 |
| G5 | 待交付版本、G4 和遗留问题确认。 |

## 实测证据

- 后端架构门禁和隔离 Maven clean verify 通过，49 项、零跳过，包含真实 HTTP 与 PostgreSQL。
- 前端 Node 24.24.0、pnpm 10.33.0。pnpm api:generate、pnpm api:check-live、pnpm check、pnpm test、pnpm build 通过。前端 8 项测试通过。
- SQL 通过空库安装、0486ffc 旧样本分段升级及必要重跑。原显式企业默认 en-US 优先于原目录 zh-CN。个人语言选择、自建菜单、历史授予和 109 条已有审计样本保留。无效企业语言样本升级时中止，企业与目录原值保持。隔离样本修正后重跑成功，pg_dump 与 pg_restore 后复核关键数据一致。
- oasdiff 1.42.0 对批准基线和真实 HTTP 导出契约只报告三个已批准的菜单操作移除。精确校验通过。额外移除 GET /auth/me 或替换批准基线的反例被拒绝。
- deploy/verify-local.sh 的生产 JAR、Nginx HTTPS 与 Chrome 158 综合验证通过。覆盖了真实业务授权和撤权、会话撤销、旧菜单深链、企业档案、审计页面和标准导航。
- git diff --check 已执行。Codex 尚未提交或推送。

## 工程工作包

| 工作包 | 实际交付 |
| --- | --- |
| S1.1 | 管理写事务检查最后一个可用入口。受控开通首位管理员、创建具名第二人、首次改密、合法授予、管理操作、撤销首位及越权反例以真实 PostgreSQL 和 HTTP 验证。第二人的角色由正常接口授予。 |
| S1.2 | 用户资料与版本、账号启停与重置分权、本人联系资料和改密、角色与有效权限。旧账号管理动作的授权在增量迁移时按实际动作拆分。 |
| S1.3 | 会话查询、指定撤销、单用户全撤和原命令核查。撤销与审计同提交，按目标账号行锁与登录串行。验证刷新竞争、重试隔离、审计回滚及客户端权限减少时取消旧请求。 |
| S1.4 | 企业档案、偏好版本、双处默认语言同步、个人选择停用与恢复、必要文案检查、独立翻译权限、标准样本恢复及占位符校验。Framework 公共契约沿用原版本。 |
| S1.5 | 删除三项遗留管理操作。菜单资产及历史授予保留，现行目录不再提供旧权限。标准树依据已发布页面与有效权限过滤，原深链进入合法落点。 |
| S1.6 | 综合本地验证和验收矩阵见本文件。产品与远端交付签收见门禁。 |

## 28 个验收单元

“已测”表示当前工作区在隔离环境覆盖所列要点。页面签收和完整业务验收归 G4。

| 单元 | 实现及当前证据 | 待核对 |
| --- | --- | --- |
| E01 | 企业档案读写分权、品牌回退、陈旧版本拒绝及实际审计已测。 | 页面签收。 |
| E02 / AP-01 | 复用八项设置、个人覆盖、版本及恢复默认。通过真实 HTTP 的版本和恢复测试。 | 按实际页面确认八项体验。 |
| E03 | 空实例开通、拒绝重复、过期后受控恢复与最后入口保护已测。用隔离夹具推进凭据时点。 | 部署环境的运维验收。 |
| US-01 | 用户查询、资料、角色摘要、最近成功登录及版本。关键词和版本冲突已测。 | 用户列表与详情体验。 |
| US-02 | 停用阻止认证并结束旧会话，重新启用沿用原身份。实际启停、拒绝目标及后续启用已测。 | 同人返岗实操。 |
| US-03 | 临时凭据、首次改密和登录，在第二名管理员链路实测。 | 初次登录体验。 |
| US-04 | 资料权限无法代替密码重置。受保护目标、最后管理员与会话处理已测。 | 正常交接体验。 |
| US-05 | 验旧密，错误旧密保留会话，成功后两条已有 Access 请求拒绝并可重新登录。 | 改密结果提示签收。 |
| US-06 | 本人资料、版本化联系邮箱维护，管理备注未进入本人响应。 | 个人账户签收。 |
| US-07 | 用户详情、授权关系和实际全局权限查询。 | 详情和授权浏览体验。 |
| AU-01 | 权限目录来自实际能力，旧菜单权限退出目录与在线判定。 | 命名和展示签收。 |
| AU-02 | 角色创建、更新、启停和版本，比对与内置角色保护实测。 | 角色页面签收。 |
| AU-03 | 合法授予第二名管理员、撤销首位、重复授权无虚假事件，真实 HTTP 已测。 | 授权操作体验。 |
| AU-05 | 角色链与有效权限共用权威查询。旧 JWT 实时重新计算全局权限。 | S2 仓储范围。 |
| AU-06 | 受保护目标、普通授予者、独立重置和启停权限实际拒绝。 | 授权提示与恢复体验。 |
| AU-07 | 同人合并权限、跨人不合并、待改密、停用、角色失效和并发，隔离 PostgreSQL 已测。 | G4 产品确认。 |
| AU-17 | 同 JWT 授撤实时生效，权限减少中止旧请求和清受限查询缓存，前端单测通过。 | S2 空闲主动同步、多端和三秒目标。 |
| SA-01 | 登录保护、限流和其他合法会话保持有效的隔离用例。 | G4 产品确认。 |
| SA-02 | 仅撤销指定会话、旧 Access 与 Refresh 拒绝，其他会话有效。 | 会话管理体验。 |
| SA-03 | 登录成功、失败、限流、退出和管理撤销可追溯，来源地址按网段脱敏。 | 日志查询体验。 |
| SA-04 | 角色定义、授撤及请求关联持久化，管理历史可查询。 | 授权追溯案例。 |
| SA-05 | 企业、人员、角色、会话、默认设置、语言和译文写入审计。会话与译文的审计写失败回滚已测。 | 明细展示验收。 |
| SA-06 | 登录及管理审计查询分权，账号停用保留历史。运维保留责任见安全运维文档。 | S3 正式归档、保留与恢复。 |
| SA-07 | 全撤结果、命令重试、保留随后合法登录、旧凭据拒绝与登录/刷新竞争已测。 | S2 完整实时体验。 |
| AP-02 | 偏好格式与真实业务传输分离，既有计量单位回归通过。 | 代表性的复杂输入及排版。 |
| AP-03 | 旧库默认冲突、语言启用前检查、停用替代、保留选择和复启恢复已有真实验证。 | 用户提示及长文案体验。 |
| AP-04 | 普通翻译分权，首条译文变量检查、标准恢复、写失败回滚已测。标准恢复以发布样本为限。 | S5 完整度、预览与导入导出。 |
| AP-05 | 标准树、旧 API 删除、旧深链、历史资产保留及 B-01 精确校验。 | 导航与窄屏体验签收。 |

## 本地 Git 交付

任务分支保留本次工作区变更，依照授权由 Chris 决定正式提交与后续交付。建议提交说明为 feat(system): 交付 SYS-S1 企业安全开通。后续产品签收和未批准的跨阶段能力另按相应任务推进。

## 文件清单

以下为 SYS-S1 验收时的历史文件清单。旧 SQL 和手工执行器可在 Flyway 接入前的提交 `630bb2e` 中查阅。截图位于本地 web/test-results/production-e2e/system-s1，包含用户、角色、会话、审计、个人账户和企业档案。

<details><summary>修改 62 个文件</summary>

- .github/workflows/web-contract.yml
- server/docs/security-operations.md
- server/scripts/apply-sql.sh
- server/wms-bootstrap/src/main/java/com/everhaven/wms/config/SecurityConfig.java
- server/wms-bootstrap/src/test/java/com/everhaven/wms/config/ContractDescription.java
- server/wms-bootstrap/src/test/java/com/everhaven/wms/config/LocalAuthIntegrationTest.java
- server/wms-bootstrap/src/test/java/com/everhaven/wms/config/WebContractTest.java
- server/wms-system/src/main/java/com/everhaven/wms/system/auth/controller/AuthAccountAdminController.java
- server/wms-system/src/main/java/com/everhaven/wms/system/auth/controller/AuthAuthorizationHistoryController.java
- server/wms-system/src/main/java/com/everhaven/wms/system/auth/controller/AuthMenuController.java
- server/wms-system/src/main/java/com/everhaven/wms/system/auth/controller/AuthRoleAdminController.java
- server/wms-system/src/main/java/com/everhaven/wms/system/auth/dto/AuthAccountPageParams.java
- server/wms-system/src/main/java/com/everhaven/wms/system/auth/dto/AuthAccountView.java
- server/wms-system/src/main/java/com/everhaven/wms/system/auth/dto/AuthAdminRequests.java
- server/wms-system/src/main/java/com/everhaven/wms/system/auth/dto/AuthMenuModels.java
- server/wms-system/src/main/java/com/everhaven/wms/system/auth/dto/AuthRoleModels.java
- server/wms-system/src/main/java/com/everhaven/wms/system/auth/entity/AuthAuditEventEntity.java
- server/wms-system/src/main/java/com/everhaven/wms/system/auth/entity/AuthRoleEntity.java
- server/wms-system/src/main/java/com/everhaven/wms/system/auth/entity/AuthSessionEntity.java
- server/wms-system/src/main/java/com/everhaven/wms/system/auth/entity/AuthUserEntity.java
- server/wms-system/src/main/java/com/everhaven/wms/system/auth/error/AuthAccountErrorCode.java
- server/wms-system/src/main/java/com/everhaven/wms/system/auth/error/AuthRoleErrorCode.java
- server/wms-system/src/main/java/com/everhaven/wms/system/auth/repository/AuthAuditEventRepository.java
- server/wms-system/src/main/java/com/everhaven/wms/system/auth/repository/AuthGlobalPermissionRepository.java
- server/wms-system/src/main/java/com/everhaven/wms/system/auth/repository/AuthPermissionRepository.java
- server/wms-system/src/main/java/com/everhaven/wms/system/auth/repository/AuthRolePermissionRepository.java
- server/wms-system/src/main/java/com/everhaven/wms/system/auth/repository/AuthSessionRepository.java
- server/wms-system/src/main/java/com/everhaven/wms/system/auth/repository/AuthUserRepository.java
- server/wms-system/src/main/java/com/everhaven/wms/system/auth/repository/AuthUserRoleRepository.java
- server/wms-system/src/main/java/com/everhaven/wms/system/auth/service/AuthAccountService.java
- server/wms-system/src/main/java/com/everhaven/wms/system/auth/service/AuthAdministratorGuard.java
- server/wms-system/src/main/java/com/everhaven/wms/system/auth/service/AuthAdministratorProvisioning.java
- server/wms-system/src/main/java/com/everhaven/wms/system/auth/service/AuthLoginAuditService.java
- server/wms-system/src/main/java/com/everhaven/wms/system/auth/service/AuthLoginService.java
- server/wms-system/src/main/java/com/everhaven/wms/system/auth/service/AuthMenuService.java
- server/wms-system/src/main/java/com/everhaven/wms/system/auth/service/AuthRoleService.java
- server/wms-system/src/main/java/com/everhaven/wms/system/auth/service/AuthSecurityAuditService.java
- server/wms-system/src/main/java/com/everhaven/wms/system/auth/service/AuthUserDetailsService.java
- server/wms-system/src/main/java/com/everhaven/wms/system/i18n/controller/I18nManagementController.java
- server/wms-system/src/main/java/com/everhaven/wms/system/i18n/dto/I18nManagementRequests.java
- server/wms-system/src/main/java/com/everhaven/wms/system/i18n/entity/LocaleEntity.java
- server/wms-system/src/main/java/com/everhaven/wms/system/i18n/error/SystemErrorCode.java
- server/wms-system/src/main/java/com/everhaven/wms/system/i18n/repository/LocaleRepository.java
- server/wms-system/src/main/java/com/everhaven/wms/system/i18n/service/LocaleManagementService.java
- server/wms-system/src/main/java/com/everhaven/wms/system/preferences/controller/PreferenceController.java
- server/wms-system/src/main/java/com/everhaven/wms/system/preferences/entity/PreferenceEntity.java
- server/wms-system/src/main/java/com/everhaven/wms/system/preferences/repository/PreferenceRepository.java
- server/wms-system/src/main/java/com/everhaven/wms/system/preferences/service/PreferenceService.java
- web/openapi/wms.json
- web/scripts/production-e2e.mjs
- web/src/app/App.vue
- web/src/app/layouts/AppAccountMenu.vue
- web/src/app/layouts/AppLayout.vue
- web/src/app/layouts/navigation-tree.test.ts
- web/src/app/router.ts
- web/src/app/runtime.ts
- web/src/pages/i18n-management/api/management.ts
- web/src/pages/i18n-management/ui/LocaleManagementPage.vue
- web/src/pages/i18n-management/ui/MessageManagementPage.vue
- web/src/shared/api/client.ts
- web/src/shared/api/generated/wms.d.ts
- web/src/shared/auth/session.ts

</details>

<details><summary>新增 38 个文件</summary>

- .github/scripts/verify-b01-openapi.py
- server/docs/system-s1-acceptance.md
- server/wms-system/src/main/java/com/everhaven/wms/system/auth/controller/AuthManagementSessionController.java
- server/wms-system/src/main/java/com/everhaven/wms/system/auth/controller/AuthPersonalAccountController.java
- server/wms-system/src/main/java/com/everhaven/wms/system/auth/dto/AuthManagementSessionModels.java
- server/wms-system/src/main/java/com/everhaven/wms/system/auth/dto/AuthPersonalAccountModels.java
- server/wms-system/src/main/java/com/everhaven/wms/system/auth/error/AuthManagementSessionErrorCode.java
- server/wms-system/src/main/java/com/everhaven/wms/system/auth/service/AuthManagementSessionService.java
- server/wms-system/src/main/java/com/everhaven/wms/system/enterprise/EnterpriseProfile.java
- server/wms-system/src/main/java/com/everhaven/wms/system/enterprise/EnterpriseProfileController.java
- server/wms-system/src/main/java/com/everhaven/wms/system/enterprise/EnterpriseProfileRepository.java
- server/wms-system/src/main/java/com/everhaven/wms/system/enterprise/EnterpriseProfileService.java
- server/wms-system/src/main/java/com/everhaven/wms/system/i18n/entity/I18nStandardTranslation.java
- server/wms-system/src/main/java/com/everhaven/wms/system/i18n/repository/I18nStandardTranslationRepository.java
- server/wms-system/src/main/java/com/everhaven/wms/system/i18n/service/I18nManagementWrites.java
- server/wms-system/src/main/java/com/everhaven/wms/system/preferences/service/EnterpriseDefaultLanguage.java
- server/wms-system/src/main/resources/db/migration/V20261213_02__administrator_grant_message.sql
- server/wms-system/src/main/resources/db/migration/V20261213_03__management_sessions.sql
- server/wms-system/src/main/resources/db/migration/V20261213_04__account_profiles.sql
- server/wms-system/src/main/resources/db/migration/V20261213_05__enterprise_profile.sql
- server/wms-system/src/main/resources/db/migration/V20261213_06__enterprise_default_locale.sql
- server/wms-system/src/main/resources/db/migration/V20261213_07__system_ui_text.sql
- server/wms-system/src/main/resources/db/migration/V20261213_08__retire_menu_management.sql
- server/wms-system/src/main/resources/db/migration/V20261213_09__translation_standards.sql
- server/wms-system/src/main/resources/db/migration/V20261213_10__role_profile_version.sql
- web/src/pages/enterprise-profile/index.ts
- web/src/pages/enterprise-profile/ui/EnterpriseProfilePage.vue
- web/src/pages/security-audit/index.ts
- web/src/pages/security-audit/ui/SecurityAuditPage.vue
- web/src/pages/security-sessions/index.ts
- web/src/pages/security-sessions/ui/SecuritySessionsPage.vue
- web/src/pages/system-account/index.ts
- web/src/pages/system-account/ui/SystemAccountPage.vue
- web/src/pages/system-roles/index.ts
- web/src/pages/system-roles/ui/SystemRolesPage.vue
- web/src/pages/system-users/index.ts
- web/src/pages/system-users/ui/SystemUsersPage.vue
- web/src/shared/auth/session.test.ts

</details>

<details><summary>删除 7 个文件</summary>

- server/wms-system/src/main/java/com/everhaven/wms/system/auth/entity/AuthMenuEntity.java
- server/wms-system/src/main/java/com/everhaven/wms/system/auth/error/AuthMenuErrorCode.java
- server/wms-system/src/main/java/com/everhaven/wms/system/auth/model/MenuSettings.java
- server/wms-system/src/main/java/com/everhaven/wms/system/auth/repository/AuthMenuRepository.java
- web/src/pages/menu-management/index.ts
- web/src/pages/menu-management/ui/MenuManagementPage.vue
- web/src/pages/menu-management/ui/menu-management.css

</details>
