-- U0 账户菜单和个人偏好分组。保留已维护的消息和译文。
CREATE TEMP TABLE u0_preferences_message (
    seed_id bigint PRIMARY KEY,
    key text NOT NULL,
    zh text NOT NULL,
    en text NOT NULL
) ON COMMIT DROP;

INSERT INTO u0_preferences_message VALUES
    (-4330, 'account.appearance', '外观', 'Appearance'),
    (-4331, 'preferences.group.regional', '语言与区域', 'Language and region'),
    (-4332, 'preferences.group.appearance', '外观', 'Appearance'),
    (-4333, 'preferences.group.data', '数据展示', 'Data display'),
    (-4334, 'preferences.theme.system', '跟随系统', 'Follow system');

INSERT INTO i18n_message (id, message_key, context, enable, revision)
SELECT seed_id, key, 'WMS Web 个人设置', true, 1 FROM u0_preferences_message
ON CONFLICT (message_key) DO NOTHING;

INSERT INTO i18n_translation (id, message_id, locale_id, message_text)
SELECT s.seed_id * 10 - tr.slot, m.id, l.id, tr.value
FROM u0_preferences_message s
JOIN i18n_message m ON m.message_key = s.key
CROSS JOIN LATERAL (VALUES (1, 'zh-CN', s.zh), (2, 'en-US', s.en)) AS tr(slot, code, value)
JOIN i18n_locale l ON l.locale_code = tr.code AND NOT l.deleted
ON CONFLICT (message_id, locale_id) DO NOTHING;
