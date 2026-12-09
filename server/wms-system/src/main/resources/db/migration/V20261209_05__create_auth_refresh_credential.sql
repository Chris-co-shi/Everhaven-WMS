CREATE TABLE auth_refresh_credential (
    digest      char(64) PRIMARY KEY,
    session_id  bigint NOT NULL,
    consumed_at timestamptz
);

COMMENT ON TABLE auth_refresh_credential IS '保存会话刷新凭据摘要及消费记录，供轮换和重放检测';
COMMENT ON COLUMN auth_refresh_credential.digest IS '随机刷新凭据的 SHA-256 摘要';
COMMENT ON COLUMN auth_refresh_credential.session_id IS '刷新凭据所属的认证会话 ID';
COMMENT ON COLUMN auth_refresh_credential.consumed_at IS '凭据被成功轮换的时间，空值表示未消费';
CREATE INDEX ix_auth_refresh_session ON auth_refresh_credential (session_id);
CREATE UNIQUE INDEX uq_auth_refresh_current ON auth_refresh_credential (session_id) WHERE consumed_at IS NULL;
