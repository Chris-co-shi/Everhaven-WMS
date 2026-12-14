package com.everhaven.wms.system.auth.repository;

import com.everhaven.wms.system.auth.entity.AuthSessionEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.Optional;

/**
 * 保存登录会话，在受保护请求中同时核对会话归属、有效期和账户状态。
 */
public interface AuthSessionRepository extends Repository<AuthSessionEntity, Long> {

    AuthSessionEntity save(AuthSessionEntity session);

    @Query("""
            select session from AuthSessionEntity session where session.userId = :userId
              and (:status is null
                or (:status = 'ENDED' and session.revokedAt is not null)
                or (:status = 'EXPIRED' and session.revokedAt is null and session.expiresAt <= :now)
                or (:status = 'ACTIVE' and session.revokedAt is null and session.expiresAt > :now))
            """)
    Page<AuthSessionEntity> findSessions(@Param("userId") Long userId, @Param("status") String status,
            @Param("now") OffsetDateTime now, Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select session from AuthSessionEntity session where session.id = :id")
    Optional<AuthSessionEntity> findForUpdate(@Param("id") Long sessionId);

    @Query("""
            select count(session) > 0
            from AuthSessionEntity session, AuthUserEntity account
            where session.id = :sessionId and session.userId = :userId
              and account.id = session.userId and account.enabled = true
              and session.revokedAt is null and session.expiresAt > :now
            """)
    boolean isActive(
            @Param("sessionId") Long sessionId, @Param("userId") Long userId,
            @Param("now") OffsetDateTime now);

    @Modifying
    @Query("""
            update AuthSessionEntity session
            set session.revokedAt = :now, session.revokedBy = :actor, session.revokeReason = :reason
            where session.userId = :userId and session.revokedAt is null and session.expiresAt > :now
            """)
    int revokeActiveForUser(
            @Param("userId") Long userId, @Param("actor") String actor,
            @Param("reason") String reason, @Param("now") OffsetDateTime now);

    @Modifying
    @Query("""
            update AuthSessionEntity session
            set session.revokedAt = :now, session.revokedBy = :actor, session.revokeReason = 'LOGOUT'
            where session.id = :sessionId and session.userId = :userId and session.revokedAt is null
            """)
    int revokeOnLogout(
            @Param("sessionId") Long sessionId, @Param("userId") Long userId,
            @Param("actor") String actor, @Param("now") OffsetDateTime now);
}
