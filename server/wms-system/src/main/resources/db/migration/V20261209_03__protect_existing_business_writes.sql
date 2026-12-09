-- 登记已开放的业务维护权限，可由管理员通过动态角色分配。
INSERT INTO auth_permission (id, code, name, scope, api_assignable)
VALUES
    (-8, 'i18n:locale:write', '维护语言', 'GLOBAL', TRUE),
    (-9, 'i18n:message:write', '维护消息与译文', 'GLOBAL', TRUE),
    (-10, 'masterdata:uom-category:write', '维护计量单位分类', 'GLOBAL', TRUE);

INSERT INTO auth_role_permission (role_id, permission_id, scope)
SELECT role.id, permission.id, role.scope
FROM auth_role role
JOIN auth_permission permission ON permission.scope = role.scope
WHERE role.code = 'SYSTEM_ADMIN' AND role.scope = 'GLOBAL'
  AND permission.code IN ('i18n:locale:write', 'i18n:message:write', 'masterdata:uom-category:write');
