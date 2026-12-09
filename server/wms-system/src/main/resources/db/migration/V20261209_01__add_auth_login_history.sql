-- 登录历史独立于在线会话生命周期，保留登录名快照和会话标识。
ALTER TABLE auth_audit_event
    ADD COLUMN login_name varchar(64),
    ADD COLUMN session_id bigint;

COMMENT ON COLUMN auth_audit_event.login_name IS '事件发生时的登录名快照，未知或超出有效长度时为空';
COMMENT ON COLUMN auth_audit_event.session_id IS '关联的认证会话 ID，在线会话清理后仍保留，失败登录为空';

-- 管理页面按登录名精确查询历史，并按事件时间倒序分页。
CREATE INDEX ix_auth_audit_login_name_time
    ON auth_audit_event (login_name, occurred_at DESC, id DESC)
    WHERE event_type IN ('LOGIN_SUCCESS', 'LOGIN_FAILED', 'LOGOUT');

-- 登录历史首页及按时间区间查询使用同一排序。
CREATE INDEX ix_auth_audit_login_time
    ON auth_audit_event (occurred_at DESC, id DESC)
    WHERE event_type IN ('LOGIN_SUCCESS', 'LOGIN_FAILED', 'LOGOUT');

INSERT INTO auth_permission (id, code, name, scope, api_assignable)
VALUES (-6, 'auth:audit:read', '查询登录审计', 'GLOBAL', FALSE);

INSERT INTO auth_role_permission (role_id, permission_id, scope)
SELECT role.id, permission.id, role.scope
FROM auth_role role
JOIN auth_permission permission ON permission.scope = role.scope
WHERE role.code = 'SYSTEM_ADMIN' AND role.scope = 'GLOBAL'
    AND permission.code = 'auth:audit:read';
