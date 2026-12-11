package com.everhaven.wms.system.auth.repository;

import com.everhaven.wms.system.auth.entity.AuthSessionEntity;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;

/**
 * 会话及限流窗口的集合清理操作。使用 SKIP LOCKED 避免等待其他清理任务或认证写入，
 * 不加载实体、不触发级联，并在调用方的同一事务内保留原有删除顺序和批次上限。
 */
public interface AuthSessionCleanupRepository extends Repository<AuthSessionEntity, Long> {
    @Modifying
    @Query(value = """
            with expired as (
                select id from auth_session where expires_at <= :cutoff
                order by expires_at, id limit :size for update skip locked
            ), removed as (
                delete from auth_session s using expired e where s.id = e.id returning s.id
            )
            delete from auth_refresh_credential r using removed s where r.session_id = s.id
            """, nativeQuery = true)
    void deleteExpiredSessionsAndCredentials(@Param("cutoff") OffsetDateTime cutoff, @Param("size") int size);

    @Modifying
    @Query(value = """
            with expired as (
                select bucket_key from auth_login_limit where expires_at <= statement_timestamp()
                order by expires_at limit :size for update skip locked
            )
            delete from auth_login_limit l using expired e where l.bucket_key = e.bucket_key
            """, nativeQuery = true)
    void deleteExpiredLoginLimits(@Param("size") int size);
}
