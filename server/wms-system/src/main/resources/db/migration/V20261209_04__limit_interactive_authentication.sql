CREATE TABLE auth_login_limit (
    bucket_key varchar(72) PRIMARY KEY,
    expires_at timestamptz NOT NULL,
    attempts   integer NOT NULL CHECK (attempts >= 0)
);

COMMENT ON TABLE auth_login_limit IS '登录和临时改密的跨实例限流窗口';
COMMENT ON COLUMN auth_login_limit.bucket_key IS '来源地址或规范化账号对应的窗口键';
COMMENT ON COLUMN auth_login_limit.expires_at IS '当前窗口的截止时间';
COMMENT ON COLUMN auth_login_limit.attempts IS '当前窗口的来源请求次数或账号尚未释放的尝试次数';

CREATE INDEX ix_auth_login_limit_expiry ON auth_login_limit (expires_at);
