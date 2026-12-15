-- 只注册新权限。角色绑定由 System 切换清单显式授予。
INSERT INTO auth_permission (id, code, name, scope, api_assignable) VALUES
    (2194300000000000000, 'page:masterdata:units', '访问计量单位目录', 'GLOBAL', true),
    (2194300000000000001, 'masterdata:uom-categories:read', '查询分类', 'GLOBAL', true),
    (2194300000000000002, 'masterdata:uom-categories:enable', '启用分类', 'GLOBAL', true),
    (2194300000000000003, 'masterdata:uom-categories:disable', '停用分类', 'GLOBAL', true),
    (2194300000000000004, 'masterdata:uom-categories:void', '作废分类', 'GLOBAL', true),
    (2194300000000000005, 'masterdata:uom-categories:delete', '删除分类', 'GLOBAL', true),
    (2194300000000000006, 'masterdata:uom-categories:history', '查看历史分类', 'GLOBAL', true),
    (2194300000000000007, 'masterdata:units:read', '查询单位', 'GLOBAL', true),
    (2194300000000000008, 'masterdata:units:write', '维护单位', 'GLOBAL', true),
    (2194300000000000009, 'masterdata:units:enable', '启用单位', 'GLOBAL', true),
    (2194300000000000010, 'masterdata:units:disable', '停用单位', 'GLOBAL', true),
    (2194300000000000011, 'masterdata:units:void', '作废单位', 'GLOBAL', true),
    (2194300000000000012, 'masterdata:units:delete', '删除单位', 'GLOBAL', true),
    (2194300000000000013, 'masterdata:units:history', '查看历史单位', 'GLOBAL', true),
    (2194300000000000014, 'masterdata:uom-categories:write', '维护分类', 'GLOBAL', true);
