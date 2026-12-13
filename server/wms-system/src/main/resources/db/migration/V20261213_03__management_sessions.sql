-- 仅首次引入会话管理动作时给内置管理员授予，重跑不恢复已撤销的授予。
WITH introduced AS (
    INSERT INTO auth_permission (id, code, name, scope, api_assignable)
    VALUES
        (-4401, 'auth:session:read', '查看用户会话', 'GLOBAL', false),
        (-4402, 'auth:session:revoke', '撤销用户指定会话', 'GLOBAL', false),
        (-4403, 'auth:session:revoke-all', '撤销用户全部会话', 'GLOBAL', false)
    ON CONFLICT (code) DO NOTHING
    RETURNING id, scope
)
INSERT INTO auth_role_permission (role_id, permission_id, scope)
SELECT role.id, introduced.id, introduced.scope
FROM introduced JOIN auth_role role ON role.scope = introduced.scope AND role.code = 'SYSTEM_ADMIN'
ON CONFLICT DO NOTHING;

-- 幂等核对按操作者、目标账号和命令标识查找已提交的全撤结果。
CREATE UNIQUE INDEX IF NOT EXISTS uq_auth_audit_session_revocation_command
ON auth_audit_event (actor_subject, target_id, (details ->> 'commandId'))
WHERE event_type = 'SESSIONS_REVOKED';

CREATE TEMP TABLE s1_session_messages (id bigint, key varchar, zh varchar, en varchar) ON COMMIT DROP;
INSERT INTO s1_session_messages VALUES
    (-4421, 'system.auth.session.invalid_revocation', '会话撤销参数不合法', 'Invalid session revocation input'),
    (-4422, 'system.auth.session.not_found', '该账号下未找到会话', 'Session not found for this account'),
    (-4423, 'system.auth.session.command_not_found', '未找到该会话撤销命令', 'Session revocation command not found'),
    (-4424, 'system.auth.session.command_conflict', '同一撤销命令不能修改原因',
        'The reason cannot change when retrying the same revocation command');

INSERT INTO i18n_message (id, message_key, context, enable, revision)
SELECT id, key, '会话管理', true, 1 FROM s1_session_messages
ON CONFLICT (message_key) DO NOTHING;

INSERT INTO i18n_translation (id, message_id, locale_id, message_text)
SELECT s.id * 10 - tr.slot, m.id, l.id, tr.value
FROM s1_session_messages s
JOIN i18n_message m ON m.message_key = s.key
CROSS JOIN LATERAL (VALUES (1, 'zh-CN', s.zh), (2, 'en-US', s.en)) AS tr(slot, code, value)
JOIN i18n_locale l ON l.locale_code = tr.code AND NOT l.deleted
ON CONFLICT (message_id, locale_id) DO NOTHING;
