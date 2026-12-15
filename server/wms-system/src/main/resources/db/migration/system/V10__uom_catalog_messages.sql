-- 计量单位目录和领域拒绝文案。
WITH labels(seq, message_key, zh_text, en_text) AS (VALUES
    (1, 'masterdata.uom.catalog', '计量单位目录', 'Unit catalog'),
    (2, 'masterdata.uom.categories', '单位分类', 'Unit categories'),
    (3, 'masterdata.uom.units', '计量单位', 'Units'),
    (4, 'masterdata.uom.no_read', '缺少读取权限，请联系授权管理员。', 'You do not have read access. Contact an access administrator.'),
    (5, 'masterdata.uom.category', '所属分类', 'Category'),
    (6, 'masterdata.uom.symbol', '符号', 'Symbol'),
    (7, 'masterdata.uom.default_scale', '默认小数位', 'Default decimal places'),
    (8, 'masterdata.uom.reference_unit', '分类基准', 'Category reference'),
    (9, 'masterdata.uom.ref_num', '比例分子', 'Ratio numerator'),
    (10, 'masterdata.uom.ref_den', '比例分母', 'Ratio denominator'),
    (11, 'masterdata.uom.ratio', '相对于分类基准的比例', 'Ratio to category reference'),
    (12, 'masterdata.uom.quantity', '数量', 'Quantity'),
    (13, 'masterdata.uom.preview', '换算试算', 'Conversion preview'),
    (14, 'masterdata.uom.check_quantity', '校验数量', 'Check quantity'),
    (15, 'masterdata.uom.source', '来源单位', 'Source unit'),
    (16, 'masterdata.uom.target', '目标单位', 'Target unit'),
    (17, 'masterdata.uom.swap', '交换来源和目标', 'Swap source and target'),
    (18, 'masterdata.uom.calculate', '试算', 'Calculate'),
    (19, 'masterdata.uom.result', '精确结果', 'Exact result'),
    (20, 'masterdata.uom.status', '状态', 'Status'),
    (21, 'masterdata.uom.unit_code', '单位编码', 'Unit code'),
    (22, 'masterdata.uom.unit_name', '单位名称', 'Unit name'),
    (23, 'masterdata.uom.affected_units', '新增引用受影响的单位（{0}）', 'Units affected for new references ({0})'),
    (25, 'masterdata.uom.category_inactive', '分类未启用', 'Category is unavailable'),
    (27, 'masterdata.uom.create_unit', '新建单位', 'Create unit'),
    (28, 'masterdata.uom.edit_unit', '编辑单位', 'Edit unit'),
    (29, 'masterdata.uom.preview_ok', '数量符合单位精度。', 'Quantity matches the unit precision.'),
    (30, 'masterdata.uom.error.dependency', '当前状态或依赖阻止该操作。', 'The current status or dependencies block this action.'),
    (31, 'masterdata.uom.error.usage_locked', '历史使用情况待核实，暂不能修改身份或删除。', 'Usage history is pending review. Identity changes and deletion are blocked.'),
    (32, 'masterdata.uom.error.invalid', '请核对单位字段和比例。', 'Check the unit fields and ratio.'),
    (33, 'masterdata.uom.error.not_found', '计量单位不存在。', 'The unit does not exist.'),
    (34, 'masterdata.uom.error.stale', '单位已被修改，请核对最新值。', 'The unit changed. Review the latest values.'),
    (35, 'masterdata.uom.error.code_exists', '单位编码已存在。', 'The unit code already exists.'),
    (36, 'masterdata.uom.error.dimension', '来源和目标单位必须属于同一分类。', 'Source and target must belong to the same category.'),
    (37, 'masterdata.uom.error.conversion_missing', '缺少可用的通用换算关系。', 'No usable conversion ratio exists.'),
    (38, 'masterdata.uom.error.scale_exceeded', '输入超出单位允许的小数位，请减少有效小数位。', 'The quantity exceeds the unit precision. Reduce its decimal places.'),
    (39, 'masterdata.uom.error.inexact', '目标单位无法精确表示该结果。', 'The target unit cannot represent the result exactly.'),
    (40, 'masterdata.uom.error.quantity_range', '请输入正数量，最多 18 位整数及 12 位小数。', 'Enter a positive quantity with up to 18 integer and 12 decimal digits.')
),
inserted_messages AS (
    INSERT INTO i18n_message (id, message_key, context, enable, revision)
    SELECT 2194300000000010000 + seq, message_key, '计量单位目录', true, 1 FROM labels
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
    SELECT 2194300000000011000 + seq, message_key, locale_code, message_text FROM texts
    ON CONFLICT (message_key, locale_code) DO NOTHING
)
INSERT INTO i18n_translation (id, message_id, locale_id, message_text)
SELECT 2194300000000012000 + t.seq, m.id, l.id, t.message_text
FROM texts t JOIN message_ids m USING (message_key) JOIN i18n_locale l USING (locale_code)
ON CONFLICT (message_id, locale_id) DO NOTHING;
