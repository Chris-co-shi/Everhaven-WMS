-- 列表搜索与筛选控件的中英文文案。
WITH labels(seq, message_key, zh_text, en_text) AS (VALUES
    (1, 'ux.list.resetfilters', '重置筛选', 'Reset filters'),
    (2, 'ux.list.morefilters', '更多筛选', 'More filters'),
    (3, 'ux.list.morefilterscount', '更多筛选（{0}）', 'More filters ({0})'),
    (4, 'ux.list.allstatuses', '全部状态', 'All statuses'),
    (5, 'ux.list.fromdate', '开始日期', 'Start date'),
    (6, 'ux.list.throughdate', '结束日期', 'End date'),
    (7, 'ux.list.daterange', '结束日期不能早于开始日期。', 'End date must be on or after start date.'),
    (8, 'system.account.searchusers', '姓名、用户名或工号', 'Name, username or employee number'),
    (9, 'system.locales.searchname', '语言名称或代码', 'Language name or code'),
    (10, 'system.messages.searchtext', '使用场景、源文案或译文', 'Context, source text or translation')
),
inserted_messages AS (
    INSERT INTO i18n_message (id, message_key, context, enable, revision)
    SELECT 2132015332908000000 + seq, message_key, '列表搜索与筛选', true, 1 FROM labels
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
    SELECT 2132015332908001000 + seq, message_key, locale_code, message_text FROM texts
    ON CONFLICT (message_key, locale_code) DO NOTHING
)
INSERT INTO i18n_translation (id, message_id, locale_id, message_text)
SELECT 2132015332908002000 + t.seq, m.id, l.id, t.message_text
FROM texts t JOIN message_ids m USING (message_key) JOIN i18n_locale l USING (locale_code)
ON CONFLICT (message_id, locale_id) DO NOTHING;
