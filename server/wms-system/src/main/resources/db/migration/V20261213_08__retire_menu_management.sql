-- 已撤出有效权限与客户接口，保留权限 ID、历史授予、菜单和译文。
UPDATE auth_permission SET api_assignable = false
WHERE code = 'system:menu:manage' AND scope = 'GLOBAL' AND api_assignable;

COMMENT ON TABLE system_menu IS '历史技术菜单配置，保留审计与升级追溯；标准导航不读取此表';
