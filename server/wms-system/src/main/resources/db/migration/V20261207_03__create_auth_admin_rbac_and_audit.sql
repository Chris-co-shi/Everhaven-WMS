-- 管理员账号接口使用的全局 RBAC 和审计表。
-- 数据库关系由应用验证，保留各表主键、唯一约束及单表 CHECK。
-- 管理角色由运维显式授予已经审核的账号。

CREATE TABLE auth_role (
    id                  bigint PRIMARY KEY,
    code                varchar(64) NOT NULL,
    name                varchar(128) NOT NULL,
    scope               varchar(16) NOT NULL,
    enabled             boolean NOT NULL DEFAULT TRUE,
    created_at          timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by          varchar(128) NOT NULL,
    updated_at          timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_by          varchar(128) NOT NULL,
    CONSTRAINT uq_auth_role_code UNIQUE (code),
    CONSTRAINT ck_auth_role_scope CHECK (scope IN ('GLOBAL', 'WAREHOUSE'))
);

COMMENT ON TABLE auth_role IS '可以授予用户的一组业务权限';
COMMENT ON COLUMN auth_role.id IS '主键，由应用生成 Snowflake ID';
COMMENT ON COLUMN auth_role.code IS '全局唯一的角色编码';
COMMENT ON COLUMN auth_role.name IS '角色的显示名称';
COMMENT ON COLUMN auth_role.scope IS '角色作用域，GLOBAL 为全局，WAREHOUSE 为仓库';
COMMENT ON COLUMN auth_role.enabled IS '是否允许角色参与授权';
COMMENT ON COLUMN auth_role.created_at IS '记录创建时间';
COMMENT ON COLUMN auth_role.created_by IS '创建操作者的用户 ID 或系统标识';
COMMENT ON COLUMN auth_role.updated_at IS '记录最近一次修改时间，由应用更新';
COMMENT ON COLUMN auth_role.updated_by IS '最近一次修改者的用户 ID 或系统标识';

CREATE TABLE auth_permission (
    id                  bigint PRIMARY KEY,
    code                varchar(128) NOT NULL,
    name                varchar(128) NOT NULL,
    scope               varchar(16) NOT NULL,
    CONSTRAINT uq_auth_permission_code UNIQUE (code),
    CONSTRAINT ck_auth_permission_scope CHECK (scope IN ('GLOBAL', 'WAREHOUSE'))
);

COMMENT ON TABLE auth_permission IS '后端识别的权限目录，例如 masterdata:uom-category:read 或 inventory:adjust';
COMMENT ON COLUMN auth_permission.id IS '主键，由应用生成 Snowflake ID';
COMMENT ON COLUMN auth_permission.code IS '后端用例识别的唯一权限编码，例如 inventory:adjust';
COMMENT ON COLUMN auth_permission.name IS '权限的显示名称';
COMMENT ON COLUMN auth_permission.scope IS '权限适用范围，GLOBAL 为全局，WAREHOUSE 为仓库';

CREATE TABLE auth_role_permission (
    role_id             bigint NOT NULL,
    permission_id       bigint NOT NULL,
    scope               varchar(16) NOT NULL,
    PRIMARY KEY (role_id, permission_id),
    CONSTRAINT ck_auth_role_permission_scope CHECK (scope IN ('GLOBAL', 'WAREHOUSE'))
);

COMMENT ON TABLE auth_role_permission IS '应用保证角色与权限的存在性及作用域一致';
COMMENT ON COLUMN auth_role_permission.role_id IS '关联的角色 ID';
COMMENT ON COLUMN auth_role_permission.permission_id IS '关联的业务权限 ID';
COMMENT ON COLUMN auth_role_permission.scope IS '角色与权限的共同作用域，应用写入时核对两者一致';

CREATE TABLE auth_user_role (
    user_id             bigint NOT NULL,
    role_id             bigint NOT NULL,
    scope               varchar(16) NOT NULL DEFAULT 'GLOBAL',
    granted_at          timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    granted_by          varchar(128) NOT NULL,
    PRIMARY KEY (user_id, role_id),
    CONSTRAINT ck_auth_user_role_global_scope CHECK (scope = 'GLOBAL')
);

COMMENT ON TABLE auth_user_role IS '用户在 WMS 全局范围内的角色授予';
COMMENT ON COLUMN auth_user_role.user_id IS '关联的 WMS 用户 ID';
COMMENT ON COLUMN auth_user_role.role_id IS '关联的角色 ID';
COMMENT ON COLUMN auth_user_role.scope IS '全局角色授予的作用域，固定为 GLOBAL';
COMMENT ON COLUMN auth_user_role.granted_at IS '授予角色的时间';
COMMENT ON COLUMN auth_user_role.granted_by IS '授予角色的用户 ID 或系统标识';
-- 仓库级角色授予由 03_auth_warehouse_roles.sql 创建。

-- 安全审计

CREATE TABLE auth_audit_event (
    id                  bigint PRIMARY KEY,
    event_type          varchar(64) NOT NULL,
    outcome             varchar(16) NOT NULL,
    occurred_at         timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    actor_subject       varchar(128),
    target_type         varchar(64),
    target_id           varchar(128),
    request_id          varchar(128),
    source_ip           inet,
    reason_code         varchar(64),
    details             jsonb NOT NULL DEFAULT '{}'::jsonb,
    CONSTRAINT ck_auth_audit_event_outcome CHECK (outcome IN ('SUCCESS', 'DENIED', 'FAILURE')),
    CONSTRAINT ck_auth_audit_event_target CHECK ((target_type IS NULL) = (target_id IS NULL)),
    CONSTRAINT ck_auth_audit_event_details CHECK (jsonb_typeof(details) = 'object')
);

-- 管理界面按账号、角色或会话查看其安全事件时间线。
CREATE INDEX ix_auth_audit_event_target_time
    ON auth_audit_event (target_type, target_id, occurred_at DESC);

COMMENT ON TABLE auth_audit_event IS '追加记录安全事件，身份和对象标识按事件发生时留存';
COMMENT ON COLUMN auth_audit_event.id IS '主键，由应用生成 Snowflake ID';
COMMENT ON COLUMN auth_audit_event.event_type IS '安全事件类型，例如 ACCOUNT_DISABLED';
COMMENT ON COLUMN auth_audit_event.outcome IS '处理结果，SUCCESS、DENIED 或 FAILURE';
COMMENT ON COLUMN auth_audit_event.occurred_at IS '安全事件发生时间';
COMMENT ON COLUMN auth_audit_event.actor_subject IS '操作者用户 ID 或系统标识，未知身份时为空';
COMMENT ON COLUMN auth_audit_event.target_type IS '被操作对象的类型';
COMMENT ON COLUMN auth_audit_event.target_id IS '事件发生时被操作对象的标识';
COMMENT ON COLUMN auth_audit_event.request_id IS '关联应用日志的请求标识';
COMMENT ON COLUMN auth_audit_event.source_ip IS '从受信任入口解析的请求来源 IP';
COMMENT ON COLUMN auth_audit_event.reason_code IS '用于检索和归类的安全事件原因码';
COMMENT ON COLUMN auth_audit_event.details IS '应用按字段白名单保存的安全事件必要上下文';

-- 保留负数 ID 作为本迁移的系统内置记录，应用生成的 Snowflake ID 为正数。
INSERT INTO auth_role (id, code, name, scope, created_by, updated_by)
VALUES (-1, 'SYSTEM_ADMIN', '系统管理员', 'GLOBAL', 'SYSTEM', 'SYSTEM');

INSERT INTO auth_permission (id, code, name, scope)
VALUES
    (-1, 'auth:user:read', '查询账号', 'GLOBAL'),
    (-2, 'auth:user:manage', '维护账号', 'GLOBAL');

INSERT INTO auth_role_permission (role_id, permission_id, scope)
VALUES (-1, -1, 'GLOBAL'), (-1, -2, 'GLOBAL');
