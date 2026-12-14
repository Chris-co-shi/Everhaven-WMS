-- 企业默认设置显示当前值与来源，补充中英文文案。
WITH labels(seq, message_key, zh_text, en_text) AS (VALUES
    (2, 'preferences.company.description', '员工未设置个人偏好时，将使用这里的设置。', 'These settings apply when employees have no personal preference.'),
    (3, 'preferences.company.presetvalue', '{0} · WMS 预设', '{0} · WMS preset'),
    (4, 'preferences.company.restorepreset', '恢复 WMS 预设', 'Restore WMS preset'),
    (5, 'preferences.theme.device', '跟随设备外观', 'Match device appearance')
),
inserted_messages AS (
    INSERT INTO i18n_message (id, message_key, context, enable, revision)
    SELECT 2132015332907000000 + seq, message_key, '企业默认设置界面', true, 1 FROM labels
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
    SELECT 2132015332907001000 + seq, message_key, locale_code, message_text FROM texts
    ON CONFLICT (message_key, locale_code) DO NOTHING
)
INSERT INTO i18n_translation (id, message_id, locale_id, message_text)
SELECT 2132015332907002000 + t.seq, m.id, l.id, t.message_text
FROM texts t JOIN message_ids m USING (message_key) JOIN i18n_locale l USING (locale_code)
ON CONFLICT (message_id, locale_id) DO NOTHING;


-- 菜单和标题共用同一名字，保留企业自行编辑过的译文。
WITH captions(locale_code, previous_text, message_text) AS (VALUES
    ('zh-CN', '系统默认偏好', '企业默认设置'),
    ('en-US', 'System preferences', 'Company defaults')
),
standard AS (
    UPDATE i18n_standard_translation t
    SET message_text = c.message_text
    FROM captions c
    WHERE t.message_key = 'navigation.preferences-defaults'
      AND t.locale_code = c.locale_code AND t.message_text = c.previous_text
),
updated AS (
    UPDATE i18n_translation t
    SET message_text = c.message_text
    FROM i18n_message m, i18n_locale l JOIN captions c ON c.locale_code = l.locale_code
    WHERE m.message_key = 'navigation.preferences-defaults'
      AND t.message_id = m.id AND t.locale_id = l.id AND t.message_text = c.previous_text
    RETURNING t.message_id
)
UPDATE i18n_message
SET revision = revision + 1
WHERE id IN (SELECT message_id FROM updated);
