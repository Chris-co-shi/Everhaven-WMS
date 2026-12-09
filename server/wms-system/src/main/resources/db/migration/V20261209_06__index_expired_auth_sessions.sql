-- 清理任务按绝对到期时间排序，每轮仅锁定该批即将清理的会话。
CREATE INDEX ix_auth_session_expiry ON auth_session (expires_at, id);
