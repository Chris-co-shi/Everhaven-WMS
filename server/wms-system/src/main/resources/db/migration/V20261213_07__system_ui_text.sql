CREATE TEMP TABLE s1_ui_text (id bigint, key varchar, zh varchar, en varchar) ON COMMIT DROP;
INSERT INTO s1_ui_text VALUES
    (-4700, 'navigation.account', '个人账户', 'My account'),
    (-4770, 'system.account.lastlogin', '最近成功登录', 'Last successful sign-in'),
    (-4701, 'navigation.enterprise', '企业档案', 'Enterprise profile'),
    (-4702, 'navigation.users', '用户管理', 'Users'),
    (-4703, 'navigation.roles', '角色管理', 'Roles'),
    (-4704, 'navigation.sessions', '会话管理', 'Sessions'),
    (-4705, 'navigation.audit', '管理审计', 'Management audit'),
    (-4706, 'navigation.security', '安全与审计', 'Security and audit'),
    (-4707, 'navigation.access', '用户与权限', 'Users and permissions'),
    (-4708, 'navigation.appsettings', '应用设置', 'Application settings'),
    (-4709, 'system.account.saved', '已保存', 'Changes saved'),
    (-4710, 'system.account.displayname', '显示名称', 'Display name'),
    (-4711, 'system.account.employeenumber', '工号', 'Employee number'),
    (-4712, 'system.account.email', '联系邮箱', 'Contact email'),
    (-4713, 'system.account.note', '备注', 'Notes'),
    (-4714, 'system.account.passwordmismatch', '两次输入的新密码不一致', 'New passwords do not match'),
    (-4715, 'system.account.changepassword', '修改密码', 'Change password'),
    (-4716, 'system.account.changepasswordimpact', '修改成功后，所有已有会话会结束，请使用新密码登录。', 'Changing your password ends all existing sessions. Sign in with your new password.'),
    (-4717, 'system.account.currentpassword', '当前密码', 'Current password'),
    (-4718, 'system.account.newpassword', '新密码', 'New password'),
    (-4719, 'system.account.confirmation', '确认新密码', 'Confirm new password'),
    (-4720, 'system.account.create', '创建用户', 'Create user'),
    (-4721, 'system.account.edit', '编辑资料', 'Edit profile'),
    (-4722, 'system.account.reset', '重置密码', 'Reset password'),
    (-4723, 'system.account.resetimpact', '该用户的所有会话会结束。用户须用临时密码完成首次改密。', 'This ends all sessions for the user. They must use the temporary password to set a new one.'),
    (-4724, 'system.account.enable', '启用账号', 'Enable account'),
    (-4725, 'system.account.disable', '停用账号', 'Disable account'),
    (-4726, 'system.account.disableimpact', '停用会阻止该用户登录，并结束其当前会话。', 'Disabling the account blocks sign-in and ends its current sessions.'),
    (-4727, 'system.account.pending', '待首次改密', 'Password change required'),
    (-4728, 'system.account.roles', '角色授权', 'Role assignments'),
    (-4729, 'system.account.permissions', '有效权限', 'Effective permissions'),
    (-4730, 'system.role.code', '角色编码', 'Role code'),
    (-4731, 'system.role.name', '角色名称', 'Role name'),
    (-4732, 'system.role.create', '创建角色', 'Create role'),
    (-4733, 'system.role.edit', '编辑角色', 'Edit role'),
    (-4734, 'system.role.builtin', '内置角色', 'Built-in role'),
    (-4735, 'system.role.grant', '授予', 'Grant'),
    (-4736, 'system.role.revoke', '撤销', 'Revoke'),
    (-4737, 'system.role.impact', '授予后，该账号拥有此角色的当前全部操作权限。', 'Granting this role gives the user all permissions currently assigned to it.'),
    (-4738, 'system.enterprise.name', '企业名称', 'Enterprise name'),
    (-4739, 'system.enterprise.shortname', '企业简称', 'Short name'),
    (-4740, 'system.session.reason', '撤销原因', 'Reason for revocation'),
    (-4741, 'system.session.createdat', '创建时间', 'Created'),
    (-4742, 'system.session.expiresat', '到期时间', 'Expires'),
    (-4743, 'system.session.revoke', '结束会话', 'End session'),
    (-4744, 'system.session.revokeall', '结束全部会话', 'End all sessions'),
    (-4745, 'system.session.lookup', '核对上次撤销结果', 'Check the previous revocation'),
    (-4746, 'system.session.revoked', '已结束 {0} 个会话。', 'Ended {0} sessions.'),
    (-4747, 'system.session.active', '有效', 'Active'),
    (-4748, 'system.session.ended', '已结束', 'Ended'),
    (-4749, 'system.session.expired', '已过期', 'Expired'),
    (-4750, 'system.audit.actor', '操作者', 'Actor'),
    (-4751, 'system.audit.target', '操作对象', 'Target'),
    (-4752, 'system.audit.event', '操作', 'Action'),
    (-4753, 'system.audit.result', '结果', 'Outcome'),
    (-4754, 'system.audit.time', '时间', 'Time'),
    (-4755, 'system.audit.request', '请求编号', 'Request ID'),
    (-4756, 'system.audit.login', '登录记录', 'Sign-in history'),
    (-4757, 'system.audit.management', '管理变更', 'Management changes'),
    (-4758, 'system.audit.detail', '变更详情', 'Change details'),
    (-4759, 'system.locale.fallback', '个人选择的语言暂不可用，已显示企业默认语言。', 'Your selected language is unavailable. The enterprise default is in use.'),
    (-4760, 'system.locale.restored', '你的个人语言选择已恢复。', 'Your preferred language has been restored.');

INSERT INTO i18n_message (id, message_key, context, enable, revision)
SELECT id, key, 'System 企业安全开通界面', true, 1 FROM s1_ui_text
ON CONFLICT (message_key) DO NOTHING;

INSERT INTO i18n_translation (id, message_id, locale_id, message_text)
SELECT s.id * 10 - tr.slot, m.id, l.id, tr.value
FROM s1_ui_text s
JOIN i18n_message m ON m.message_key = s.key
CROSS JOIN LATERAL (VALUES (1, 'zh-CN', s.zh), (2, 'en-US', s.en)) AS tr(slot, code, value)
JOIN i18n_locale l ON l.locale_code = tr.code AND NOT l.deleted
ON CONFLICT (message_id, locale_id) DO NOTHING;
