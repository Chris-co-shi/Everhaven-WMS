-- 默认保留既有角色与权限的运维管理边界。应用新建角色时显式标记其可管理性。
ALTER TABLE auth_role ADD COLUMN api_managed boolean NOT NULL DEFAULT FALSE;
ALTER TABLE auth_permission ADD COLUMN api_assignable boolean NOT NULL DEFAULT FALSE;

COMMENT ON COLUMN auth_role.api_managed IS '是否允许通过管理 API 授予或撤销该角色';
COMMENT ON COLUMN auth_permission.api_assignable IS '是否允许通过管理 API 将该权限配置到可转授角色';

-- 首批开放账号查询权限作为可配置、可转授的业务权限。
UPDATE auth_permission
SET api_assignable = TRUE
WHERE code = 'auth:user:read' AND scope = 'GLOBAL';

-- 管理权限由既有运维角色持有。接口运行时按权限关系判断调用方。
INSERT INTO auth_permission (id, code, name, scope)
VALUES
    (-3, 'auth:role:read', '查询角色和权限目录', 'GLOBAL'),
    (-4, 'auth:role:create', '创建全局角色', 'GLOBAL'),
    (-5, 'auth:role:grant', '授予和撤销全局角色', 'GLOBAL');

INSERT INTO auth_role_permission (role_id, permission_id, scope)
SELECT role.id, permission.id, role.scope
FROM auth_role role
JOIN auth_permission permission ON permission.scope = role.scope
WHERE role.code = 'SYSTEM_ADMIN' AND role.scope = 'GLOBAL'
    AND permission.code IN ('auth:role:read', 'auth:role:create', 'auth:role:grant');
