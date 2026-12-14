-- 角色权限配置页的中英文文案。
WITH labels(seq, message_key, zh_text, en_text) AS (VALUES
    (1, 'system.role.permissions', '角色权限', 'Role permissions'),
    (2, 'system.role.back', '返回角色管理', 'Back to roles'),
    (3, 'system.role.available', '可分配权限', 'Available permissions'),
    (4, 'system.role.selectedcount', '已选 {0} 项', '{0} selected'),
    (5, 'system.role.permissionmodules', '业务模块', 'Business modules'),
    (6, 'system.role.allpermissions', '全部模块', 'All modules'),
    (7, 'system.role.module.accounts', '用户与权限', 'Users and permissions'),
    (8, 'system.role.module.settings', '应用设置', 'Application settings'),
    (9, 'system.role.module.masterdata', '基础资料', 'Master data'),
    (10, 'system.role.module.inventory', '库存管理', 'Inventory'),
    (11, 'system.role.module.other', '其他', 'Other'),
    (12, 'system.role.searchpermissions', '权限名称、业务对象或权限编码', 'Permission name, business object or code'),
    (13, 'system.role.nomatches', '没有匹配的权限。', 'No matching permissions.'),
    (14, 'system.role.noselection', '还没有选择权限。', 'No permissions selected.'),
    (15, 'system.role.remove', '移除', 'Remove'),
    (16, 'system.role.removepermission', '移除 {0}', 'Remove {0}'),
    (17, 'system.role.pagesummary', '第 {0} / {1} 页，共 {2} 项', 'Page {0} of {1}, {2} items'),
    (18, 'system.role.permission.uomdetail', '允许保存和删除计量单位分类。', 'Allows saving and deleting unit categories.'),
    (19, 'system.role.added', '新增权限', 'Added permissions'),
    (20, 'system.role.removed', '移除权限', 'Removed permissions'),
    (21, 'system.role.reviewchanges', '核对角色权限变更', 'Review role permission changes'),
    (22, 'system.role.reviewimpact', '保存后，已分配该角色的用户会按更新后的角色权限访问。', 'After saving, users assigned this role will have its updated permissions.'),
    (23, 'system.role.confirmsave', '确认并保存', 'Confirm and save'),
    (24, 'system.role.latestchanges', '角色的最新变更', 'Latest changes to this role')
),
inserted_messages AS (
    INSERT INTO i18n_message (id, message_key, context, enable, revision)
    SELECT 2132015332909000000 + seq, message_key, '角色权限配置', true, 1 FROM labels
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
    SELECT 2132015332909001000 + seq, message_key, locale_code, message_text FROM texts
    ON CONFLICT (message_key, locale_code) DO NOTHING
)
INSERT INTO i18n_translation (id, message_id, locale_id, message_text)
SELECT 2132015332909002000 + t.seq, m.id, l.id, t.message_text
FROM texts t JOIN message_ids m USING (message_key) JOIN i18n_locale l USING (locale_code)
ON CONFLICT (message_id, locale_id) DO NOTHING;
