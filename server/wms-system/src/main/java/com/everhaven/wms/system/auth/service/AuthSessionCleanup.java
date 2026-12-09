package com.everhaven.wms.system.auth.service;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;

/**
 * 分批清理已经过保留宽限的会话、关联的刷新凭据及过期限流状态。
 */
@Service
@RequiredArgsConstructor
public class AuthSessionCleanup {

    private final JdbcClient jdbc;

    @Transactional
    public void cleanup(OffsetDateTime sessionCutoff, int batchSize) {
        jdbc.sql("""
                with expired as (
                    select id from auth_session where expires_at <= :cutoff
                    order by expires_at, id limit :size for update skip locked
                ), removed as (
                    delete from auth_session s using expired e where s.id = e.id returning s.id
                )
                delete from auth_refresh_credential r using removed s where r.session_id = s.id
                """).param("cutoff", sessionCutoff).param("size", batchSize).update();
        jdbc.sql("""
                with expired as (
                    select bucket_key from auth_login_limit where expires_at <= statement_timestamp()
                    order by expires_at limit :size for update skip locked
                )
                delete from auth_login_limit l using expired e where l.bucket_key = e.bucket_key
                """).param("size", batchSize).update();
    }
}
