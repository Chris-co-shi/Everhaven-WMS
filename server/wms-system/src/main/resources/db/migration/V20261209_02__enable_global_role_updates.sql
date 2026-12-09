COMMENT ON COLUMN auth_role.api_managed IS '是否允许通过管理 API 修改角色、启停角色和维护授予';

INSERT INTO auth_permission (id, code, name, scope)
VALUES (-7, 'auth:role:update', '编辑和启停全局角色', 'GLOBAL');

INSERT INTO auth_role_permission (role_id, permission_id, scope)
SELECT role.id, permission.id, role.scope
FROM auth_role role
JOIN auth_permission permission ON permission.scope = role.scope
WHERE role.code = 'SYSTEM_ADMIN' AND role.scope = 'GLOBAL'
    AND permission.code = 'auth:role:update';
