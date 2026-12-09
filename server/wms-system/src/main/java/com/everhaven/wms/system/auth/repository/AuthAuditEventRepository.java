package com.everhaven.wms.system.auth.repository;

import com.everhaven.wms.system.auth.entity.AuthAuditEventEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;

/**
 * 追加安全审计事件，按账号、登录名和时间查询独立的登录历史。
 */
public interface AuthAuditEventRepository extends Repository<AuthAuditEventEntity, Long> {

    AuthAuditEventEntity save(AuthAuditEventEntity event);

    @Query("""
            select event from AuthAuditEventEntity event
            where event.eventType in ('LOGIN_SUCCESS', 'LOGIN_FAILED', 'LOGOUT')
              and (:userId is null or (event.targetType = 'USER' and event.targetId = :userId))
              and (:username is null or event.loginName = :username)
              and (cast(:fromTime as OffsetDateTime) is null or event.occurredAt >= :fromTime)
              and (cast(:toTime as OffsetDateTime) is null or event.occurredAt < :toTime)
              and (:outcome is null or event.outcome = :outcome)
            """)
    Page<AuthAuditEventEntity> findLoginHistory(
            @Param("userId") String userId, @Param("username") String username,
            @Param("fromTime") OffsetDateTime from, @Param("toTime") OffsetDateTime to,
            @Param("outcome") String outcome, Pageable pageable);

    @Query("""
            select event from AuthAuditEventEntity event
            where event.eventType in ('ROLE_CREATED', 'ROLE_UPDATED', 'ROLE_ENABLED', 'ROLE_DISABLED',
                                      'ROLE_GRANTED', 'ROLE_REVOKED', 'ADMIN_ACCESS_DENIED')
              and (:actor is null or event.actorSubject = :actor)
              and (cast(:fromTime as OffsetDateTime) is null or event.occurredAt >= :fromTime)
              and (cast(:toTime as OffsetDateTime) is null or event.occurredAt < :toTime)
            """)
    Page<AuthAuditEventEntity> findAuthorizationHistory(
            @Param("actor") String actor, @Param("fromTime") OffsetDateTime from,
            @Param("toTime") OffsetDateTime to, Pageable pageable);
}
