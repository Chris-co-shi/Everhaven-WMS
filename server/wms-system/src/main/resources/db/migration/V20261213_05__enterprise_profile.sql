CREATE TABLE IF NOT EXISTS system_enterprise_profile (
    id bigint PRIMARY KEY CHECK (id = -4500),
    version bigint NOT NULL DEFAULT 0 CHECK (version >= 0),
    name varchar(160),
    short_name varchar(80)
);
COMMENT ON TABLE system_enterprise_profile IS '单实例企业档案，尚未配置时由 WMS 显示产品品牌';

INSERT INTO system_enterprise_profile (id) VALUES (-4500) ON CONFLICT (id) DO NOTHING;

WITH introduced AS (
    INSERT INTO auth_permission (id, code, name, scope, api_assignable)
    VALUES
        (-4501, 'system:enterprise:read', '读取企业档案', 'GLOBAL', false),
        (-4502, 'system:enterprise:write', '维护企业档案', 'GLOBAL', false)
    ON CONFLICT (code) DO NOTHING
    RETURNING id, scope
)
INSERT INTO auth_role_permission (role_id, permission_id, scope)
SELECT role.id, introduced.id, introduced.scope FROM introduced
JOIN auth_role role ON role.scope = introduced.scope AND role.code = 'SYSTEM_ADMIN'
ON CONFLICT DO NOTHING;

INSERT INTO i18n_message (id, message_key, context, enable, revision)
VALUES (-4426, 'system.enterprise.invalid', '维护企业档案', true, 1)
ON CONFLICT (message_key) DO NOTHING;

INSERT INTO i18n_translation (id, message_id, locale_id, message_text)
SELECT tr.id, m.id, l.id, tr.value
FROM i18n_message m
CROSS JOIN (VALUES
    (-44261, 'zh-CN', '企业档案字段不合法'),
    (-44262, 'en-US', 'Invalid enterprise profile field')
) AS tr(id, code, value)
JOIN i18n_locale l ON l.locale_code = tr.code AND NOT l.deleted
WHERE m.message_key = 'system.enterprise.invalid'
ON CONFLICT (message_id, locale_id) DO NOTHING;
