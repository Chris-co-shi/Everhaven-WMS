-- 会话管理的账号选择和待选择状态。
WITH labels(seq, message_key, zh_text, en_text) AS (VALUES
    (1, 'system.session.account', '账号', 'Account'),
    (2, 'system.session.selectaccount', '请选择账号', 'Select an account'),
    (3, 'system.session.searchaccount', '输入用户名、显示名称或工号', 'Search by username, display name, or employee number'),
    (4, 'system.session.selectaccountempty', '选择账号后查看该账号的会话。', 'Select an account to view its sessions.')
),
inserted_messages AS (
    INSERT INTO i18n_message (id, message_key, context, enable, revision)
    SELECT 2132015332910000000 + seq, message_key, '会话管理', true, 1 FROM labels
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
    SELECT 2132015332910001000 + seq, message_key, locale_code, message_text FROM texts
    ON CONFLICT (message_key, locale_code) DO NOTHING
)
INSERT INTO i18n_translation (id, message_id, locale_id, message_text)
SELECT 2132015332910002000 + t.seq, m.id, l.id, t.message_text
FROM texts t JOIN message_ids m USING (message_key) JOIN i18n_locale l USING (locale_code)
ON CONFLICT (message_id, locale_id) DO NOTHING;
