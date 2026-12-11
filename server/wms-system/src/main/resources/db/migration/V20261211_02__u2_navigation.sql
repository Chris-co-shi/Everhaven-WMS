-- U2：只迁移未编辑的原始系统菜单。由 apply-sql.sh 在单事务执行。
-- 旧数据库如已配置权限、层级、标签或停用状态，保留配置并由管理员按实际业务调整。
-- 不改变已有节点 ID、权限定义或路由；升级前备份，回退使用升级前备份。
LOCK TABLE system_menu IN SHARE ROW EXCLUSIVE MODE;

CREATE TEMP TABLE u2_navigation_text (
    seed_id bigint PRIMARY KEY, key text NOT NULL, zh text NOT NULL, en text NOT NULL
) ON COMMIT DROP;

INSERT INTO u2_navigation_text VALUES
    (-4340, 'navigation.masterdata', '基础资料', 'Master data'),
    (-4341, 'navigation.system-management', '系统管理', 'System management'),
    (-4342, 'navigation.no-entry', '暂无可用功能', 'No available features'),
    (-4343, 'navigation.no-entry-detail', '当前账号没有可用的业务导航入口。请联系管理员确认菜单及权限，或使用账户菜单。',
        'No business navigation is available for this account. Contact your administrator or use the account menu.'),
    (-4344, 'navigation.home', '返回可用功能', 'Return to available features'),
    (-4345, 'navigation.location', '当前位置', 'Current location');

INSERT INTO i18n_message (id, message_key, context, enable, revision)
SELECT seed_id, key, 'WMS Web 业务导航', true, 1 FROM u2_navigation_text
ON CONFLICT (message_key) DO NOTHING;

INSERT INTO i18n_translation (id, message_id, locale_id, message_text)
SELECT s.seed_id * 10 - tr.slot, m.id, l.id, tr.value
FROM u2_navigation_text s
JOIN i18n_message m ON m.message_key = s.key
CROSS JOIN LATERAL (VALUES (1, 'zh-CN', s.zh), (2, 'en-US', s.en)) AS tr(slot, code, value)
JOIN i18n_locale l ON l.locale_code = tr.code AND NOT l.deleted
ON CONFLICT (message_id, locale_id) DO NOTHING;

-- 同时校验原分组和叶节点：不能把受父组限制的入口移到无权限限制的分组。
CREATE TEMP TABLE u2_original_admin ON COMMIT DROP AS
SELECT id FROM system_menu
WHERE id = -102 AND code = 'administration' AND type = 'GROUP'
  AND parent_id IS NULL AND route_name IS NULL AND permission_code IS NULL
  AND message_key = 'navigation.administration' AND icon = 'folder'
  AND sort_order = 20 AND visible AND enabled AND version = 0;

CREATE TEMP TABLE u2_original_category ON COMMIT DROP AS
SELECT item.id FROM system_menu item JOIN u2_original_admin parent ON parent.id = item.parent_id
WHERE item.id = -501 AND item.code = 'uom-categories' AND item.type = 'PAGE'
  AND item.message_key = 'navigation.uom-categories' AND item.route_name = 'uom-categories'
  AND item.permission_code IS NULL AND item.icon = 'menu'
  AND item.sort_order = 50 AND item.visible AND item.enabled AND item.version = 0
  AND NOT EXISTS (SELECT 1 FROM system_menu WHERE code = 'masterdata');

INSERT INTO system_menu (id, code, type, message_key, route_name, icon, sort_order, visible, enabled,
                         created_at, created_by, updated_at, updated_by)
SELECT -502, 'masterdata', 'GROUP', 'navigation.masterdata', NULL, 'folder', 10, true, true,
       CURRENT_TIMESTAMP, 'SYSTEM', CURRENT_TIMESTAMP, 'SYSTEM'
WHERE EXISTS (SELECT 1 FROM u2_original_category)
ON CONFLICT (code) DO NOTHING;

UPDATE system_menu SET parent_id = -502, version = version + 1,
    updated_at = CURRENT_TIMESTAMP, updated_by = 'SYSTEM'
WHERE id IN (SELECT id FROM u2_original_category)
  AND EXISTS (SELECT 1 FROM system_menu WHERE id = -502 AND code = 'masterdata' AND type = 'GROUP');

-- 只有未编辑分组、未编辑原消息时才更新默认分组名称；保留客户维护的标签。
UPDATE system_menu SET message_key = 'navigation.system-management', version = version + 1,
    updated_at = CURRENT_TIMESTAMP, updated_by = 'SYSTEM'
WHERE id IN (SELECT id FROM u2_original_admin)
  AND EXISTS (
      SELECT 1 FROM i18n_message WHERE message_key = 'navigation.administration' AND revision = 1 AND enable
  )
  AND NOT EXISTS (
      SELECT 1 FROM i18n_message m JOIN i18n_translation t ON t.message_id = m.id
      JOIN i18n_locale l ON l.id = t.locale_id
      WHERE m.message_key = 'navigation.administration'
        AND NOT ((l.locale_code = 'zh-CN' AND t.message_text IN ('系统配置', '系统设置'))
                 OR (l.locale_code = 'en-US' AND t.message_text = 'Administration'))
  );

-- 原空概览保留 ID 及历史路由兼容，仅隐藏未编辑的默认菜单。
UPDATE system_menu SET visible = false, version = version + 1,
    updated_at = CURRENT_TIMESTAMP, updated_by = 'SYSTEM'
WHERE id = -101 AND code = 'system' AND type = 'PAGE' AND parent_id IS NULL
  AND message_key = 'navigation.system' AND route_name = 'system' AND permission_code IS NULL
  AND icon = 'grid' AND sort_order = 10 AND visible AND enabled AND version = 0;
