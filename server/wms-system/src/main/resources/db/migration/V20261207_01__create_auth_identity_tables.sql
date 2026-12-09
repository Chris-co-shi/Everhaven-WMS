-- WMS 账号、密码凭证与会话。
-- 在 WMS 数据源配置的当前 schema 内执行。由应用生成 bigint Snowflake ID。
-- 关联 ID 由应用在写入事务内校验。
-- 手动执行时，使用与 WMS 数据源一致的 search_path 并在一个事务中应用本文件。

CREATE TABLE auth_user (
    id              bigint PRIMARY KEY,
    username        varchar(64) NOT NULL,
    display_name    varchar(128) NOT NULL,
    status          varchar(16) NOT NULL DEFAULT 'ACTIVE',
    created_at      timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by      varchar(128) NOT NULL,
    updated_at      timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_by      varchar(128) NOT NULL,
    CONSTRAINT uq_auth_user_username UNIQUE (username),
    CONSTRAINT ck_auth_user_username CHECK (
        username <> '' AND username = lower(btrim(username))
    ),
    CONSTRAINT ck_auth_user_status CHECK (status IN ('ACTIVE', 'DISABLED'))
);

COMMENT ON TABLE auth_user IS 'WMS 本地账号与启停状态';
COMMENT ON COLUMN auth_user.id IS '主键，由应用生成 Snowflake ID';
COMMENT ON COLUMN auth_user.username IS '应用规范化后的唯一登录名，JWT sub 使用稳定的用户 ID';
COMMENT ON COLUMN auth_user.display_name IS '在 WMS 操作界面展示的用户名称';
COMMENT ON COLUMN auth_user.status IS '账号状态，ACTIVE 表示启用，DISABLED 表示停用';
COMMENT ON COLUMN auth_user.created_at IS '记录创建时间';
COMMENT ON COLUMN auth_user.created_by IS '创建操作者的用户 ID 或系统标识';
COMMENT ON COLUMN auth_user.updated_at IS '记录最近一次修改时间，由应用更新';
COMMENT ON COLUMN auth_user.updated_by IS '最近一次修改者的用户 ID 或系统标识';

CREATE TABLE auth_user_credential (
    user_id                 bigint PRIMARY KEY,
    password_hash           varchar(255) NOT NULL,
    password_changed_at     timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    must_change_password    boolean NOT NULL DEFAULT FALSE
);

COMMENT ON TABLE auth_user_credential IS '每个账号至多一份本地密码凭证';
COMMENT ON COLUMN auth_user_credential.user_id IS '本地密码凭证所属的用户 ID，同时是本表主键';
COMMENT ON COLUMN auth_user_credential.password_hash IS 'Spring Security PasswordEncoder 生成的带算法标识的密码哈希';
COMMENT ON COLUMN auth_user_credential.password_changed_at IS '当前密码哈希最近一次更换时间';
COMMENT ON COLUMN auth_user_credential.must_change_password IS '是否必须先完成改密再签发业务访问令牌';

CREATE TABLE auth_session (
    id                  bigint PRIMARY KEY,
    user_id             bigint NOT NULL,
    created_at          timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    expires_at          timestamptz NOT NULL,
    revoked_at          timestamptz,
    revoked_by          varchar(128),
    revoke_reason       varchar(64),
    CONSTRAINT ck_auth_session_expiration CHECK (expires_at > created_at),
    CONSTRAINT ck_auth_session_revocation CHECK (
        (revoked_at IS NULL AND revoked_by IS NULL AND revoke_reason IS NULL)
        OR (
            revoked_at IS NOT NULL AND revoked_at >= created_at
            AND revoked_by IS NOT NULL AND revoke_reason IS NOT NULL
        )
    )
);

-- 停用账号、重置密码等操作需要按用户锁定或撤销相关会话。
CREATE INDEX ix_auth_session_user_id ON auth_session (user_id);

COMMENT ON TABLE auth_session IS '每次登录创建一个独立会话，Access JWT 的 sid 引用本表主键';
COMMENT ON COLUMN auth_session.id IS '会话主键，作为 Access JWT 的 sid';
COMMENT ON COLUMN auth_session.user_id IS '关联的 WMS 用户 ID';
COMMENT ON COLUMN auth_session.created_at IS '登录成功后建立服务端会话的时间';
COMMENT ON COLUMN auth_session.expires_at IS '会话绝对到期时间，访问令牌和刷新令牌的寿命均受此限制';
COMMENT ON COLUMN auth_session.revoked_at IS '记录主动撤销的时间，空值表示尚未撤销';
COMMENT ON COLUMN auth_session.revoked_by IS '撤销会话的用户 ID 或系统标识';
COMMENT ON COLUMN auth_session.revoke_reason IS '会话撤销原因码，例如 LOGOUT、ACCOUNT_DISABLED 或 PASSWORD_RESET';
