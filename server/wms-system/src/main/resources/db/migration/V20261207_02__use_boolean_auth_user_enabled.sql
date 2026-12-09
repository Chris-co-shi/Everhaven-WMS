-- 将已部署的两态账号状态迁移为布尔字段，保留已有账号的启停效果。
ALTER TABLE auth_user
    DROP CONSTRAINT ck_auth_user_status,
    ALTER COLUMN status DROP DEFAULT,
    ALTER COLUMN status TYPE boolean USING (status = 'ACTIVE');

ALTER TABLE auth_user RENAME COLUMN status TO enabled;

ALTER TABLE auth_user ALTER COLUMN enabled SET DEFAULT TRUE;

COMMENT ON COLUMN auth_user.enabled IS '账号是否启用，FALSE 时拒绝登录和已有会话';
