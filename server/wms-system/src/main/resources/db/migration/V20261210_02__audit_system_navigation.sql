-- 阶段 3 菜单 JPA 审计补充：在 V20261210_01 后用单事务执行。
-- 历史菜单没有操作者或时间记录；以 SYSTEM 和迁移时刻补齐。
ALTER TABLE system_menu
    ADD COLUMN IF NOT EXISTS created_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    ADD COLUMN IF NOT EXISTS created_by varchar(128) NOT NULL DEFAULT 'SYSTEM',
    ADD COLUMN IF NOT EXISTS updated_at timestamptz NOT NULL DEFAULT CURRENT_TIMESTAMP,
    ADD COLUMN IF NOT EXISTS updated_by varchar(128) NOT NULL DEFAULT 'SYSTEM';

ALTER TABLE system_menu
    ALTER COLUMN created_at DROP DEFAULT,
    ALTER COLUMN created_by DROP DEFAULT,
    ALTER COLUMN updated_at DROP DEFAULT,
    ALTER COLUMN updated_by DROP DEFAULT;
