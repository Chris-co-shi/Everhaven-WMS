package com.everhaven.wms.system.auth.repository;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.Optional;

/**
 * 在会话行锁覆盖的同一事务中维护刷新凭据的摘要与消费记录。
 */
@Repository
@RequiredArgsConstructor
public class AuthRefreshCredentials {

    private final JdbcClient jdbc;

    public Optional<Credential> find(String digest) {
        return jdbc.sql("""
                select session_id, consumed_at from auth_refresh_credential where digest = :digest
                """).param("digest", digest)
                .query((row, index) -> new Credential(row.getLong("session_id"),
                        row.getObject("consumed_at", OffsetDateTime.class)))
                .optional();
    }

    public void add(String digest, long sessionId) {
        jdbc.sql("""
                insert into auth_refresh_credential (digest, session_id) values (:digest, :sessionId)
                """).param("digest", digest).param("sessionId", sessionId).update();
    }

    public void consume(String digest, OffsetDateTime now) {
        jdbc.sql("update auth_refresh_credential set consumed_at = :now where digest = :digest")
                .param("digest", digest).param("now", now).update();
    }

    /**
     * 刷新凭据对应的会话及成功轮换时间。
     */
    public record Credential(long sessionId, OffsetDateTime consumedAt) {
    }
}
