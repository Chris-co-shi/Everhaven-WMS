INSERT INTO i18n_message (id, message_key, context, enable, revision)
VALUES (-4382, 'system.auth.role.account_password_change_required', '内置管理员授予条件', true, 1)
ON CONFLICT (message_key) DO NOTHING;

INSERT INTO i18n_translation (id, message_id, locale_id, message_text)
SELECT tr.id, m.id, l.id, tr.value
FROM i18n_message m
CROSS JOIN (VALUES
    (-43821, 'zh-CN', '账号完成首次改密后才能授予系统管理员角色'),
    (-43822, 'en-US', 'The account must complete its first password change before receiving the system administrator role')
) AS tr(id, code, value)
JOIN i18n_locale l ON l.locale_code = tr.code AND NOT l.deleted
WHERE m.message_key = 'system.auth.role.account_password_change_required'
ON CONFLICT (message_id, locale_id) DO NOTHING;
