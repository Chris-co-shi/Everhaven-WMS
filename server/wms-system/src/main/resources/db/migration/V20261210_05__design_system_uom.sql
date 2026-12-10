-- 要求阶段 4 SQL；保留已有译文、菜单及管理员配置。
BEGIN;

CREATE TEMP TABLE stage5_ui_text (
    seed_id bigint PRIMARY KEY,
    key text NOT NULL,
    zh text NOT NULL,
    en text NOT NULL
) ON COMMIT DROP;

INSERT INTO stage5_ui_text (seed_id, key, zh, en) VALUES
    (-4301, 'navigation.uom-categories', '计量单位分类', 'Unit categories'),
    (-4302, 'uom.category.code', '分类编码', 'Category code'),
    (-4303, 'uom.category.name', '分类名称', 'Category name'),
    (-4304, 'uom.category.search', '按编码或名称搜索', 'Search by code or name'),
    (-4305, 'uom.category.edit', '编辑计量单位分类', 'Edit unit category'),
    (-4306, 'uom.category.create', '新建计量单位分类', 'Create unit category'),
    (-4307, 'uom.category.delete', '删除分类 {0}？', 'Delete category {0}?'),
    (-4308, 'uom.category.find', '按引用定位分类', 'Find a category by reference'),
    (-4309, 'common.maxlength255', '最多输入 255 个字符。', 'Enter at most 255 characters.'),
    (-4310, 'common.sortascending', '升序', 'Sort ascending'),
    (-4311, 'common.sortdescending', '降序', 'Sort descending'),
    (-4312, 'common.clearsort', '清除排序', 'Clear sort'),
    (-4313, 'common.help', '帮助', 'Help'),
    (-4314, 'system.common.invaliddecimal', '请输入满足字段精度和范围要求的十进制数。', 'Enter a decimal within the allowed scale and range.'),
    (-4315, 'uom.category.editdescription', '填写分类编码和名称。', 'Enter the category code and name.'),
    (-4316, 'stage5.grid.title', '草稿表格验证', 'Draft grid verification'),
    (-4317, 'stage5.grid.quantity', '数量', 'Quantity'),
    (-4318, 'stage5.grid.add', '新增草稿行', 'Add draft row'),
    (-4319, 'stage5.grid.validate', '校验草稿', 'Validate draft'),
    (-4320, 'masterdata.uom_category.error.invalid', '分类编码和名称须为 1 到 255 个字符。', 'Category code and name must contain 1 to 255 characters.'),
    (-4321, 'masterdata.uom_category.error.code_exists', '分类编码已存在。', 'This category code already exists.'),
    (-4322, 'masterdata.uom_category.error.not_found', '计量单位分类不存在。', 'The unit category no longer exists.'),
    (-4323, 'masterdata.uom_category.error.stale', '分类已被修改或删除。', 'The category has changed or been deleted.');

INSERT INTO i18n_message (id, message_key, context, enable, revision)
SELECT seed_id, key, 'WMS Web 界面', true, 1 FROM stage5_ui_text
ON CONFLICT (message_key) DO NOTHING;

INSERT INTO i18n_translation (id, message_id, locale_id, message_text)
SELECT s.seed_id * 10 - tr.slot, m.id, l.id, tr.value
FROM stage5_ui_text s
JOIN i18n_message m ON m.message_key = s.key
CROSS JOIN LATERAL (VALUES (1, 'zh-CN', s.zh), (2, 'en-US', s.en)) AS tr(slot, code, value)
JOIN i18n_locale l ON l.locale_code = tr.code AND NOT l.deleted
ON CONFLICT (message_id, locale_id) DO NOTHING;

INSERT INTO system_menu (id, code, type, parent_id, message_key, route_name, permission_code,
                         icon, sort_order, visible, enabled, created_at, created_by, updated_at, updated_by)
SELECT -501, 'uom-categories', 'PAGE', id, 'navigation.uom-categories', 'uom-categories',
       NULL, 'menu', 50, true, true, CURRENT_TIMESTAMP, 'SYSTEM', CURRENT_TIMESTAMP, 'SYSTEM'
FROM system_menu WHERE code = 'administration' AND type = 'GROUP'
ON CONFLICT (code) DO NOTHING;

COMMIT;
