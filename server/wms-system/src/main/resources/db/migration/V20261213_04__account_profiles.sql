ALTER TABLE auth_user
    ADD COLUMN IF NOT EXISTS employee_number varchar(64),
    ADD COLUMN IF NOT EXISTS email varchar(254),
    ADD COLUMN IF NOT EXISTS note varchar(1000),
    ADD COLUMN IF NOT EXISTS version bigint NOT NULL DEFAULT 0 CHECK (version >= 0);

-- 老角色已经具有这两个动作。仅在新动作首次引入时保留原有授权，重跑不恢复撤权。
WITH introduced AS (
    INSERT INTO auth_permission (id, code, name, scope, api_assignable)
    VALUES
        (-4404, 'auth:user:reset-password', '重置用户密码', 'GLOBAL', false),
        (-4405, 'auth:user:set-enabled', '启用或停用用户账号', 'GLOBAL', false)
    ON CONFLICT (code) DO NOTHING
    RETURNING id, scope
)
INSERT INTO auth_role_permission (role_id, permission_id, scope)
SELECT old.role_id, introduced.id, introduced.scope
FROM auth_role_permission old
JOIN auth_permission legacy ON legacy.id = old.permission_id AND legacy.scope = old.scope
JOIN introduced ON introduced.scope = old.scope
WHERE legacy.code = 'auth:user:manage'
ON CONFLICT DO NOTHING;

INSERT INTO i18n_message (id, message_key, context, enable, revision)
VALUES (-4425, 'system.auth.account.incorrect_password', '本人主动改密', true, 1)
ON CONFLICT (message_key) DO NOTHING;

INSERT INTO i18n_translation (id, message_id, locale_id, message_text)
SELECT tr.id, m.id, l.id, tr.value
FROM i18n_message m
CROSS JOIN (VALUES
    (-44251, 'zh-CN', '当前密码不正确'),
    (-44252, 'en-US', 'The current password is incorrect')
) AS tr(id, code, value)
JOIN i18n_locale l ON l.locale_code = tr.code AND NOT l.deleted
WHERE m.message_key = 'system.auth.account.incorrect_password'
ON CONFLICT (message_id, locale_id) DO NOTHING;
