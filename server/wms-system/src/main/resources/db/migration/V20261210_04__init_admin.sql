-- EverHaven WMS 本地联调账号。仅在隔离开发库执行。
-- 使用与 WMS 数据源一致的 schema，要求已部署认证和 RBAC 表。
-- 用户名及密码均为 admin，角色为内置全局 SYSTEM_ADMIN。
BEGIN;

DO $seed$
    DECLARE
        admin_id CONSTANT bigint := 2130972888600145920;
        admin_role_id bigint;
    BEGIN
        SELECT id INTO STRICT admin_role_id
        FROM auth_role
        WHERE code = 'SYSTEM_ADMIN' AND scope = 'GLOBAL' AND enabled;

        -- 若用户名或主键已存在，事务失败并保留现有账号和角色。
        INSERT INTO auth_user (id, username, display_name, enabled, created_by, updated_by)
        VALUES (admin_id, 'admin', 'admin', true, 'LOCAL_SEED', 'LOCAL_SEED');

        INSERT INTO auth_user_credential (user_id, password_hash, must_change_password)
        VALUES (admin_id, '{pbkdf2-wms-v1}8797ab4a73ad14717f81ae27106a93cc1e6e4c2657f52c37e8711fc870498765f44c4d73b7d1bc3b07d43686c7efb053', false);

        INSERT INTO auth_user_role (user_id, role_id, scope, granted_by)
        VALUES (admin_id, admin_role_id, 'GLOBAL', 'LOCAL_SEED');
    END
$seed$;

COMMIT;
