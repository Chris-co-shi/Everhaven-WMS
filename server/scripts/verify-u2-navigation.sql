-- 仅用于 CI 隔离库。模拟旧库已自定义父分组权限和菜单归属，验证升级不覆盖。
BEGIN;
UPDATE system_menu SET permission_code = 'system:menu:manage' WHERE code = 'administration';
\ir ../wms-system/src/main/resources/db/migration/V20261211_02__u2_navigation.sql
DO $verify$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM system_menu child JOIN system_menu parent ON parent.id = child.parent_id
        WHERE child.code = 'uom-categories' AND child.sort_order = 50 AND child.version = 0
          AND parent.code = 'administration' AND parent.permission_code = 'system:menu:manage'
    ) OR EXISTS (SELECT 1 FROM system_menu WHERE code = 'masterdata') THEN
        RAISE EXCEPTION 'U2 不得迁移客户自定义菜单或放宽父分组授权';
    END IF;
END
$verify$;
ROLLBACK;

-- 仅分类自定义时亦保留其原位置。
BEGIN;
UPDATE system_menu SET sort_order = 77, version = 1 WHERE code = 'uom-categories';
\ir ../wms-system/src/main/resources/db/migration/V20261211_02__u2_navigation.sql
DO $verify$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM system_menu child JOIN system_menu parent ON parent.id = child.parent_id
        WHERE child.code = 'uom-categories' AND child.sort_order = 77 AND child.version = 1
          AND parent.code = 'administration'
    ) OR EXISTS (SELECT 1 FROM system_menu WHERE code = 'masterdata') THEN
        RAISE EXCEPTION 'U2 不得迁移客户已编辑的分类菜单';
    END IF;
END
$verify$;
ROLLBACK;

-- 默认旧库升级，在隔离事务验证后回滚；正式测试库由发布脚本升级并再次执行。
BEGIN;
\ir ../wms-system/src/main/resources/db/migration/V20261211_02__u2_navigation.sql
DO $verify$
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM system_menu child JOIN system_menu parent ON parent.id = child.parent_id
        WHERE child.id = -501 AND child.version = 1 AND child.route_name = 'uom-categories'
          AND parent.id = -502 AND parent.code = 'masterdata'
    ) OR NOT EXISTS (SELECT 1 FROM system_menu WHERE id = -102 AND message_key = 'navigation.system-management')
      OR NOT EXISTS (SELECT 1 FROM system_menu WHERE id = -101 AND NOT visible) THEN
        RAISE EXCEPTION 'U2 默认菜单迁移结果不正确';
    END IF;
END
$verify$;
ROLLBACK;
