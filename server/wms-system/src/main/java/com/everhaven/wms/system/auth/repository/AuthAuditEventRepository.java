package com.everhaven.wms.system.auth.repository;

import com.everhaven.wms.system.auth.entity.AuthAuditEventEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * 追加安全审计事件，按账号、登录名和时间查询独立的登录历史。
 */
public interface AuthAuditEventRepository extends Repository<AuthAuditEventEntity, Long> {

    AuthAuditEventEntity save(AuthAuditEventEntity event);

    @Query("""
            select event.targetId as userId, max(event.occurredAt) as occurredAt
            from AuthAuditEventEntity event
            where event.eventType = 'LOGIN_SUCCESS' and event.targetType = 'USER' and event.targetId in :userIds
            group by event.targetId
            """)
    List<LastLogin> findLastSuccessfulLogins(@Param("userIds") Collection<String> userIds);

    @Query("""
            select event from AuthAuditEventEntity event
            where event.eventType = 'LOGIN_SUCCESS' and event.targetType = 'USER'
              and event.targetId = :userId and event.sessionId in :sessionIds
            order by event.occurredAt desc, event.id desc
            """)
    List<AuthAuditEventEntity> findSessionLogins(@Param("userId") String userId, @Param("sessionIds") Collection<Long> sessionIds);

    /** 单个账号的最近成功登录摘要，供用户列表与详情显示。 */
    interface LastLogin {
        String getUserId();
        OffsetDateTime getOccurredAt();
    }

    /** 全撤命令结果随成功审计持久化，允许客户端确认原请求的提交结果。 */
    @Query(value = """
            select * from auth_audit_event
            where event_type = 'SESSIONS_REVOKED' and actor_subject = :actor and target_id = :target
              and details ->> 'commandId' = :commandId
            """, nativeQuery = true)
    Optional<AuthAuditEventEntity> findSessionRevocationCommand(@Param("actor") String actor,
            @Param("target") String target, @Param("commandId") String commandId);

    @Query("""
            select event from AuthAuditEventEntity event
            where event.eventType in ('LOGIN_SUCCESS', 'LOGIN_FAILED', 'LOGOUT', 'LOGIN_LIMITED',
                                      'SESSION_REVOKED', 'SESSIONS_REVOKED', 'SESSION_REFRESH_REVOKED')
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
            where (:management = true and event.eventType not in ('LOGIN_SUCCESS', 'LOGIN_FAILED', 'LOGOUT', 'LOGIN_LIMITED')
                or event.eventType in ('ROLE_CREATED', 'ROLE_UPDATED', 'ROLE_ENABLED', 'ROLE_DISABLED',
                                       'ROLE_GRANTED', 'ROLE_REVOKED', 'ADMIN_ACCESS_DENIED'))
              and (:eventType is null or event.eventType = :eventType)
              and (:actor is null or event.actorSubject = :actor)
              and (cast(:fromTime as OffsetDateTime) is null or event.occurredAt >= :fromTime)
              and (cast(:toTime as OffsetDateTime) is null or event.occurredAt < :toTime)
            """)
    Page<AuthAuditEventEntity> findManagementEvents(
            @Param("management") boolean management, @Param("eventType") String eventType,
            @Param("actor") String actor, @Param("fromTime") OffsetDateTime from,
            @Param("toTime") OffsetDateTime to, Pageable pageable);
}
