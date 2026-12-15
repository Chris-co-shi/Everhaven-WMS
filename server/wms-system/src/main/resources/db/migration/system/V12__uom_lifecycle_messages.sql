-- 计量目录生命周期、授权操作和历史页面文案。
WITH labels(seq, message_key, zh_text, en_text) AS (VALUES
    (1, 'masterdata.uom.enabled', '启用', 'Enabled'),
    (2, 'masterdata.uom.disabled', '停用', 'Disabled'),
    (3, 'masterdata.uom.void', '作废', 'Void'),
    (4, 'masterdata.uom.enable', '启用', 'Enable'),
    (5, 'masterdata.uom.disable', '停用', 'Disable'),
    (6, 'masterdata.uom.delete', '删除', 'Delete'),
    (7, 'masterdata.uom.save', '保存', 'Save'),
    (8, 'masterdata.uom.history', '对象历史', 'Object history'),
    (9, 'masterdata.uom.reason', '操作原因', 'Reason'),
    (10, 'masterdata.uom.result_code', '结果', 'Result'),
    (11, 'masterdata.uom.actor', '操作者', 'Actor'),
    (12, 'masterdata.uom.event_time', '事件时间', 'Event time'),
    (13, 'masterdata.uom.before', '变更前', 'Before'),
    (14, 'masterdata.uom.after', '变更后', 'After'),
    (15, 'masterdata.uom.correlation', '问题编号', 'Request correlation'),
    (16, 'masterdata.uom.event_id', '领域事件 ID', 'Domain event ID'),
    (17, 'masterdata.uom.check_receipt', '查询命令回执', 'Check command receipt'),
    (18, 'masterdata.uom.category_disable_warning', '分类停用会阻止下属单位新增引用，单位自身状态保持原样。', 'Disabling this category prevents new references to its units. Unit statuses are preserved.'),
    (19, 'masterdata.uom.error.command_conflict', '请求标识已用于其他内容。', 'This request ID was used for different content.'),
    (20, 'masterdata.uom.error.command_not_found', '未查到成功命令回执。', 'No successful receipt was found for this command.'),
    (21, 'masterdata.uom.blocked_dependency', '状态或依赖阻止该操作。', 'The current status or dependencies block this action.'),
    (22, 'masterdata.uom.blocked_usage', '历史使用情况待核实。', 'Usage history is pending review.'),
    (23, 'masterdata.uom.latest_revision', '最新版本', 'Latest revision'),
    (24, 'masterdata.uom.operation_help', '确认影响并填写操作原因。', 'Review the impact and enter a reason.'),
    (25, 'masterdata.uom.operation_success', '操作已完成。', 'Change recorded.')
),
inserted_messages AS (
    INSERT INTO i18n_message (id, message_key, context, enable, revision)
    SELECT 2194300000000020000 + seq, message_key, '计量目录生命周期', true, 1 FROM labels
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
    SELECT 2194300000000021000 + seq, message_key, locale_code, message_text FROM texts
    ON CONFLICT (message_key, locale_code) DO NOTHING
)
INSERT INTO i18n_translation (id, message_id, locale_id, message_text)
SELECT 2194300000000022000 + t.seq, m.id, l.id, t.message_text
FROM texts t JOIN message_ids m USING (message_key) JOIN i18n_locale l USING (locale_code)
ON CONFLICT (message_id, locale_id) DO NOTHING;
