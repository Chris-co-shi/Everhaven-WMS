-- 阶段 3：在 V20261209 基线上整文件执行。临时表及其读取共用本文件的事务。
-- 升级前备份目标库；出错时回滚事务，已提交且需撤回时用升级前备份恢复。
BEGIN;

CREATE TABLE IF NOT EXISTS system_menu (
    id              bigint PRIMARY KEY,
    code            varchar(64) NOT NULL UNIQUE,
    type            varchar(8) NOT NULL CHECK (type IN ('GROUP', 'PAGE')),
    parent_id       bigint,
    message_key     varchar(160) NOT NULL,
    route_name      varchar(64),
    permission_code varchar(128),
    icon            varchar(32),
    sort_order      integer NOT NULL CHECK (sort_order >= 0),
    visible         boolean NOT NULL,
    enabled         boolean NOT NULL,
    version         integer NOT NULL DEFAULT 0 CHECK (version >= 0),
    CHECK (parent_id IS NULL OR parent_id <> id),
    CHECK ((type = 'GROUP' AND route_name IS NULL) OR (type = 'PAGE' AND route_name IS NOT NULL))
);
-- 兼容此前已创建但尚无审计列的菜单表。V20261210_02 仍负责移除历史回填默认值。
ALTER TABLE system_menu
    ADD COLUMN IF NOT EXISTS created_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    ADD COLUMN IF NOT EXISTS created_by varchar(128) NOT NULL DEFAULT 'SYSTEM',
    ADD COLUMN IF NOT EXISTS updated_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    ADD COLUMN IF NOT EXISTS updated_by varchar(128) NOT NULL DEFAULT 'SYSTEM';

COMMENT ON TABLE system_menu IS '数据库导航配置；分组层级由菜单服务在同一结构写锁内验证';
COMMENT ON COLUMN system_menu.code IS '稳定业务编码，初始化不覆盖同编码的现有菜单';
COMMENT ON COLUMN system_menu.route_name IS '前后端约定的静态路由名，不能配置组件、脚本或 URL';
COMMENT ON COLUMN system_menu.permission_code IS '附加的全局权限，页面固有权限仍然生效';

-- 首次引入权限时给内置管理员授予。重跑不恢复已撤销的授予。
WITH new_permission AS (
    INSERT INTO auth_permission (id, code, name, scope, api_assignable)
    VALUES (-101, 'system:menu:manage', '维护系统菜单', 'GLOBAL', true)
    ON CONFLICT (code) DO NOTHING
    RETURNING id, scope
)
INSERT INTO auth_role_permission (role_id, permission_id, scope)
SELECT r.id, p.id, p.scope FROM auth_role r
JOIN new_permission p ON p.scope = r.scope
WHERE r.code = 'SYSTEM_ADMIN';

-- 负数为脚本保留的系统 ID；按业务键获取真实主键，复用已由用户建立的消息和语言。
-- 客户维护的消息说明、启停状态和译文均保留。
CREATE TEMP TABLE stage3_menu_text (
    seed_id bigint PRIMARY KEY, key varchar(160), context varchar(1000), zh text, en text
) ON COMMIT DROP;

INSERT INTO stage3_menu_text VALUES
    (-3101, 'navigation.system', '系统概览菜单', '系统管理', 'System'),
    (-3102, 'navigation.administration', '系统配置菜单分组', '系统配置', 'Administration'),
    (-3103, 'navigation.languages', '语言管理菜单', '语言管理', 'Languages'),
    (-3104, 'navigation.messages', '消息与译文菜单', '消息与译文', 'Messages and translations'),
    (-3105, 'navigation.menus', '菜单维护入口', '菜单管理', 'Menus'),
    (-3106, 'system.menu.invalid', '菜单维护字段校验失败', '菜单字段不合法', 'Invalid menu field'),
    (-3107, 'system.menu.invalid_parent', '菜单层级父节点无效或导致循环', '请选用不属于当前子树的现有父分组',
            'Select an existing parent group outside this subtree'),
    (-3108, 'system.menu.not_found', '菜单维护目标不存在', '菜单不存在', 'Menu not found'),
    (-3109, 'auth.logoutunconfirmed', '退出时服务端撤销结果未知', '已退出此页面，服务端会话的撤销结果暂时无法确认。',
            'You are signed out of this page. Server-side revocation could not be confirmed.');

INSERT INTO i18n_message (id, message_key, context, enable, revision)
SELECT seed_id, key, context, true, 1 FROM stage3_menu_text
ON CONFLICT (message_key) DO NOTHING;

INSERT INTO i18n_translation (id, message_id, locale_id, message_text)
SELECT s.seed_id * 10 - tr.slot, m.id, l.id, tr.value
FROM stage3_menu_text s
JOIN i18n_message m ON m.message_key = s.key
CROSS JOIN LATERAL (VALUES (1, 'zh-CN', s.zh), (2, 'en-US', s.en)) AS tr(slot, locale_code, value)
JOIN i18n_locale l ON l.locale_code = tr.locale_code AND NOT l.deleted
ON CONFLICT (message_id, locale_id) DO NOTHING;

-- 按稳定 code 初始化：保留既有节点的顺序、层级、权限、标签和停用状态。
INSERT INTO system_menu (id, code, type, message_key, route_name, icon, sort_order, visible, enabled,
                         created_at, created_by, updated_at, updated_by)
VALUES (-101, 'system', 'PAGE', 'navigation.system', 'system', 'grid', 10, true, true,
        CURRENT_TIMESTAMP, 'SYSTEM', CURRENT_TIMESTAMP, 'SYSTEM'),
       (-102, 'administration', 'GROUP', 'navigation.administration', NULL, 'folder', 20, true, true,
        CURRENT_TIMESTAMP, 'SYSTEM', CURRENT_TIMESTAMP, 'SYSTEM')
ON CONFLICT (code) DO NOTHING;

INSERT INTO system_menu (id, code, type, parent_id, message_key, route_name, permission_code, icon,
                         sort_order, visible, enabled, created_at, created_by, updated_at, updated_by)
SELECT leaf.id, leaf.code, 'PAGE', parent.id, leaf.key, leaf.code, leaf.permission, leaf.icon,
       leaf.sort_order, true, true, CURRENT_TIMESTAMP, 'SYSTEM', CURRENT_TIMESTAMP, 'SYSTEM'
FROM system_menu parent
CROSS JOIN (VALUES
    (-103, 'languages', 'navigation.languages', NULL, 'languages', 10),
    (-104, 'messages', 'navigation.messages', NULL, 'messages', 20),
    (-105, 'menus', 'navigation.menus', 'system:menu:manage', 'menu', 30)
) AS leaf(id, code, key, permission, icon, sort_order)
WHERE parent.code = 'administration'
ON CONFLICT (code) DO NOTHING;

-- 既有结构漂移或既有同名父节点不是分组时中止升级，避免形成无效导航。
DO $check$
BEGIN
    IF EXISTS (
        SELECT FROM system_menu child LEFT JOIN system_menu parent ON parent.id = child.parent_id
        WHERE child.parent_id IS NOT NULL AND (parent.id IS NULL OR parent.type <> 'GROUP')
    ) THEN
        RAISE EXCEPTION '系统菜单存在无效父分组，请核对现有配置';
    END IF;
END
$check$;

COMMIT;
