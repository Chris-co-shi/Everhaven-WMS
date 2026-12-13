INSERT INTO i18n_message (id, message_key, context, enable, revision)
VALUES (-4381, 'system.auth.account.last_administrator', '最后有效管理入口保护', true, 1)
ON CONFLICT (message_key) DO NOTHING;

INSERT INTO i18n_translation (id, message_id, locale_id, message_text)
SELECT tr.id, m.id, l.id, tr.value
FROM i18n_message m
CROSS JOIN (VALUES
    (-43811, 'zh-CN', '此操作会使系统失去最后一个有效管理入口'),
    (-43812, 'en-US', 'This operation would remove the last usable administrator account')
) AS tr(id, code, value)
JOIN i18n_locale l ON l.locale_code = tr.code AND NOT l.deleted
WHERE m.message_key = 'system.auth.account.last_administrator'
ON CONFLICT (message_id, locale_id) DO NOTHING;
