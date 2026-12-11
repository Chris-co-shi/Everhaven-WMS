-- U3 列表状态与 U4 写入恢复。保留已维护的消息和译文。
CREATE TEMP TABLE u4_write_message (
    seed_id bigint PRIMARY KEY,
    key text NOT NULL,
    zh text NOT NULL,
    en text NOT NULL
) ON COMMIT DROP;

INSERT INTO u4_write_message VALUES
    (-4370, 'ux.write.readlatest', '读取最新数据', 'Read latest values'),
    (-4371, 'ux.write.latestfields', '服务端最新值，请与上方草稿核对。', 'Compare the latest server values with your draft above.'),
    (-4372, 'ux.write.confirmlatest', '已核对，保留草稿', 'Keep draft after review'),
    (-4373, 'ux.write.checkresult', '请在列表中按业务编码核查操作结果。仍无法确认时，请联系管理员。', 'Check the result in the list by business code. If it remains unclear, contact an administrator.'),
    (-4374, 'ux.write.checkpreferences', '请核对最新设置。若无法确认操作是否生效，请联系管理员。', 'Review the latest preferences. If the outcome remains unclear, contact an administrator.'),
    (-4375, 'ux.list.clearquery', '清空查询', 'Clear search'),
    (-4376, 'ux.list.total', '共 {0} 条', '{0} results'),
    (-4377, 'ux.list.refreshing', '正在刷新…', 'Refreshing…'),
    (-4378, 'ux.write.savedobject', '已保存 {0}。', 'Saved {0}.'),
    (-4379, 'ux.write.deletedobject', '已删除 {0}。', 'Deleted {0}.');

INSERT INTO i18n_message (id, message_key, context, enable, revision)
SELECT seed_id, key, 'WMS Web 操作反馈', true, 1 FROM u4_write_message
ON CONFLICT (message_key) DO NOTHING;

INSERT INTO i18n_translation (id, message_id, locale_id, message_text)
SELECT s.seed_id * 10 - tr.slot, m.id, l.id, tr.value
FROM u4_write_message s
JOIN i18n_message m ON m.message_key = s.key
CROSS JOIN LATERAL (VALUES (1, 'zh-CN', s.zh), (2, 'en-US', s.en)) AS tr(slot, code, value)
JOIN i18n_locale l ON l.locale_code = tr.code AND NOT l.deleted
ON CONFLICT (message_id, locale_id) DO NOTHING;
