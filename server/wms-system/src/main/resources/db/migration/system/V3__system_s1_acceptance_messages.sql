-- SYS-S1 产品验收整改新增中英文界面文案，保留已有定义及个人维护的译文。
WITH labels(seq, message_key, zh_text, en_text) AS (VALUES
    (1, 'common.status', '状态', 'Status'),
    (2, 'common.unknown', '未知', 'Unknown'),
    (3, 'system.write.permissionlost', '当前账号的操作权限已变化，无法提交。请关闭窗口，使用仍有权限的功能。', 'Your permission for this action changed. Close this window to continue with actions you can still use.'),
    (4, 'system.session.identity', '登录环境', 'Sign-in environment'),
    (5, 'system.session.reference', '会话编号', 'Session ID'),
    (6, 'system.session.singleimpact', '此操作只会结束下方会话。该会话需重新登录。', 'Only the session below will end. It will require signing in again.'),
    (7, 'system.session.allimpact', '此账号当前的所有有效会话都会结束，相关客户端需重新登录。', 'All active sessions for this account will end and require signing in again.'),
    (8, 'system.messages.source', '源文案', 'Source text'),
    (9, 'system.messages.sourcewithlocale', '源文案 · {0}', 'Source text · {0}'),
    (10, 'system.messages.targetlocale', '目标语言', 'Target language'),
    (11, 'system.messages.targetwithlocale', '译文 · {0}', 'Translation · {0}'),
    (12, 'system.messages.advanced', '技术查询', 'Technical details'),
    (13, 'system.messages.missingtext', '暂无文案', 'No text'),
    (14, 'system.messages.translationsaved', '已保存译文。', 'Translation saved.'),
    (15, 'system.messages.duplicatetranslation', '已有 {0} 条消息使用相同译文。确认可复用后继续保存。', 'The same translation is used by {0} other messages. Confirm it suits this context before saving.'),
    (16, 'system.audit.actorid', '操作者账号编号', 'Operator account ID'),
    (17, 'system.audit.diagnostics', '诊断信息', 'Diagnostics'),
    (18, 'system.audit.recordid', '记录编号', 'Record ID'),
    (19, 'system.audit.provisioning', '管理员开通终端', 'Administrator provisioning console'),
    (20, 'system.audit.permissionchanges', '新增 {0} 项权限，移除 {1} 项权限', '{0} permissions added, {1} removed'),
    (21, 'system.audit.outcomes.success', '成功', 'Succeeded'),
    (22, 'system.audit.outcomes.failure', '失败', 'Failed'),
    (23, 'system.audit.outcomes.denied', '已拒绝', 'Denied'),
    (24, 'system.audit.targets.user', '用户', 'User'),
    (25, 'system.audit.targets.role', '角色', 'Role'),
    (26, 'system.audit.targets.locale', '语言', 'Language'),
    (27, 'system.audit.targets.i18n_message', '消息与译文', 'Messages and translations'),
    (28, 'system.audit.targets.enterprise', '企业档案', 'Company profile'),
    (29, 'system.audit.targets.system_preference', '企业默认设置', 'Company defaults'),
    (30, 'system.audit.events.login_success', '登录成功', 'Signed in'),
    (31, 'system.audit.events.login_failed', '登录失败', 'Sign-in failed'),
    (32, 'system.audit.events.login_limited', '登录受限', 'Sign-in throttled'),
    (33, 'system.audit.events.logout', '退出登录', 'Signed out'),
    (34, 'system.audit.events.session_revoked', '结束指定会话', 'Ended a specific session'),
    (35, 'system.audit.events.sessions_revoked', '结束账号全部会话', 'Ended all account sessions'),
    (36, 'system.audit.events.session_refresh_revoked', '结束异常刷新会话', 'Ended session after refresh token reuse'),
    (37, 'system.audit.events.admin_access_denied', '管理操作被拒绝', 'Administrative action denied'),
    (38, 'system.audit.events.account_created', '创建用户', 'Created user'),
    (39, 'system.audit.events.account_profile_updated', '修改用户资料', 'Updated user profile'),
    (40, 'system.audit.events.account_contact_updated', '修改本人联系方式', 'Updated own contact information'),
    (41, 'system.audit.events.account_enabled', '启用用户', 'Enabled user'),
    (42, 'system.audit.events.account_disabled', '停用用户', 'Disabled user'),
    (43, 'system.audit.events.password_changed', '修改密码', 'Changed password'),
    (44, 'system.audit.events.password_reset', '重置密码', 'Reset password'),
    (45, 'system.audit.events.role_created', '创建角色', 'Created role'),
    (46, 'system.audit.events.role_updated', '修改角色', 'Updated role'),
    (47, 'system.audit.events.role_enabled', '启用角色', 'Enabled role'),
    (48, 'system.audit.events.role_disabled', '停用角色', 'Disabled role'),
    (49, 'system.audit.events.role_granted', '授予角色', 'Granted role'),
    (50, 'system.audit.events.role_revoked', '移除角色', 'Removed role'),
    (51, 'system.audit.events.enterprise_profile_updated', '修改企业档案', 'Updated company profile'),
    (52, 'system.audit.events.system_defaults_updated', '修改企业默认设置', 'Updated company defaults'),
    (53, 'system.audit.events.enterprise_default_language_changed', '切换企业默认语言', 'Changed company default language'),
    (54, 'system.audit.events.locale_created', '新增语言', 'Created language'),
    (55, 'system.audit.events.locale_updated', '修改语言', 'Updated language'),
    (56, 'system.audit.events.locale_archived', '归档语言', 'Archived language'),
    (57, 'system.audit.events.i18n_message_created', '新增消息', 'Created message'),
    (58, 'system.audit.events.i18n_message_updated', '修改消息定义', 'Updated message definition'),
    (59, 'system.audit.events.i18n_translation_saved', '保存译文', 'Saved translation'),
    (60, 'system.audit.events.i18n_translation_restored', '恢复标准译文', 'Restored standard translation')
),
inserted_messages AS (
    INSERT INTO i18n_message (id, message_key, context, enable, revision)
    SELECT 2132015332906000000 + seq, message_key, '系统管理界面', true, 1 FROM labels
    ON CONFLICT (message_key) DO NOTHING
    RETURNING id, message_key
),
message_ids AS (
    SELECT id, message_key FROM inserted_messages
    UNION ALL
    SELECT m.id, m.message_key FROM i18n_message m JOIN labels l USING (message_key)
),
texts AS (
    SELECT seq * 2 AS seq, message_key, 'zh-CN' AS locale_code, zh_text AS message_text FROM labels
    UNION ALL
    SELECT seq * 2 + 1, message_key, 'en-US', en_text FROM labels
),
standard AS (
    INSERT INTO i18n_standard_translation (id, message_key, locale_code, message_text)
    SELECT 2132015332906001000 + seq, message_key, locale_code, message_text FROM texts
    ON CONFLICT (message_key, locale_code) DO NOTHING
)
INSERT INTO i18n_translation (id, message_id, locale_id, message_text)
SELECT 2132015332906002000 + t.seq, m.id, l.id, t.message_text
FROM texts t JOIN message_ids m USING (message_key) JOIN i18n_locale l USING (locale_code)
ON CONFLICT (message_id, locale_id) DO NOTHING;

-- 为 S1 既有通用说明补充真实使用场景，保留已自行维护的说明和全部译文。
UPDATE i18n_message
SET context = CASE
        WHEN message_key = 'system.session.revoked' THEN '会话管理 · 管理员结束会话后的结果提示'
        WHEN message_key LIKE 'system.session.%' THEN '会话管理 · 查阅、识别和结束登录会话'
        WHEN message_key LIKE 'system.account.%' THEN '用户管理 · 建户、资料维护和账号状态'
        WHEN message_key LIKE 'system.role.%' THEN '角色管理 · 维护全局职责及用户授撤角色'
        WHEN message_key LIKE 'system.audit.%' THEN '管理审计 · 查询登录和管理操作记录'
        WHEN message_key LIKE 'system.enterprise.%' THEN '企业档案 · 查看和维护企业名称'
        WHEN message_key LIKE 'system.locale.%' THEN '语言管理 · 查看语言及切换企业默认语言'
    END,
    revision = revision + 1
WHERE context = 'System 企业安全开通界面'
  AND (message_key LIKE 'system.session.%' OR message_key LIKE 'system.account.%'
       OR message_key LIKE 'system.role.%' OR message_key LIKE 'system.audit.%'
       OR message_key LIKE 'system.enterprise.%' OR message_key LIKE 'system.locale.%');
