package com.everhaven.wms.system.auth.entity;

import com.everhaven.wms.common.id.SnowflakeId;
import com.everhaven.wms.system.auth.model.AuthAuditActor;
import com.everhaven.wms.system.auth.model.LoginAuditContext;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import java.net.InetAddress;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.List;

/**
 * 追加账号、角色及登录生命周期事件。登录信息以事件发生时的快照留存。
 */
@Entity
@Getter
@Table(name = "auth_audit_event")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AuthAuditEventEntity {

    @Id
    @SnowflakeId
    private Long id;

    @Column(name = "event_type", nullable = false, length = 64)
    private String eventType;

    @Column(nullable = false, length = 16)
    private String outcome;

    @Column(name = "occurred_at", nullable = false)
    private OffsetDateTime occurredAt;

    @Column(name = "actor_subject", length = 128)
    private String actorSubject;

    @Column(name = "target_type", length = 64)
    private String targetType;

    @Column(name = "target_id", length = 128)
    private String targetId;

    @Column(name = "login_name", length = 64)
    private String loginName;

    @Column(name = "session_id")
    private Long sessionId;

    @JdbcTypeCode(SqlTypes.INET)
    @Column(name = "source_ip")
    private InetAddress sourceIp;

    @Column(name = "request_id", length = 128)
    private String requestId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(nullable = false, columnDefinition = "jsonb")
    private Map<String, Object> details = Map.of();

    public static AuthAuditEventEntity accountSuccess(
            String eventType, Long userId, AuthAuditActor actor, OffsetDateTime occurredAt) {
        return success(eventType, "USER", userId, actor, occurredAt);
    }

    /** 在业务写事务内建立关键变更成功事件，明细由调用方提供非敏感业务字段。 */
    public static AuthAuditEventEntity managementSuccess(
            String eventType, String targetType, Long targetId, AuthAuditActor actor,
            OffsetDateTime occurredAt, Map<String, Object> details) {
        var event = success(eventType, targetType, targetId, actor, occurredAt);
        event.details = Map.copyOf(details);
        return event;
    }

    public static AuthAuditEventEntity roleSuccess(
            String eventType, Long roleId, AuthAuditActor actor, OffsetDateTime occurredAt) {
        return success(eventType, "ROLE", roleId, actor, occurredAt);
    }

    public static AuthAuditEventEntity roleUpdated(Long roleId, AuthAuditActor actor, OffsetDateTime occurredAt,
            List<String> added, List<String> removed) {
        var event = roleSuccess("ROLE_UPDATED", roleId, actor, occurredAt);
        event.details = Map.of("permissionsAdded", List.copyOf(added), "permissionsRemoved", List.copyOf(removed));
        return event;
    }

    public static AuthAuditEventEntity adminDenied(
            AuthAuditActor actor, OffsetDateTime occurredAt, String method, String route) {
        var event = new AuthAuditEventEntity();
        event.eventType = "ADMIN_ACCESS_DENIED";
        event.outcome = "DENIED";
        event.actorSubject = actor.subject();
        event.requestId = actor.requestId();
        event.occurredAt = occurredAt;
        event.details = Map.of("method", method, "route", route);
        return event;
    }

    public static AuthAuditEventEntity roleAssignmentSuccess(
            String eventType, Long userId, Long roleId, AuthAuditActor actor, OffsetDateTime occurredAt) {
        var event = success(eventType, "USER", userId, actor, occurredAt);
        event.details = Map.of("roleId", roleId.toString());
        return event;
    }

    public static AuthAuditEventEntity loginSucceeded(
            Long userId, String username, Long sessionId, LoginAuditContext context, OffsetDateTime occurredAt) {
        var event = accountSuccess("LOGIN_SUCCESS", userId,
                new AuthAuditActor(userId.toString(), context.requestId()), occurredAt);
        event.setLoginContext(username, sessionId, context);
        return event;
    }

    /** 追加口令校验前发生的限流拒绝。 */
    public static AuthAuditEventEntity loginLimited(Long userId, String username, LoginAuditContext context,
                                                   OffsetDateTime occurredAt) {
        var event = loginFailed(userId, username, context, occurredAt);
        event.eventType = "LOGIN_LIMITED";
        return event;
    }

    /** 管理撤销只记录账号、会话、原因及请求关联。 */
    public static AuthAuditEventEntity sessionRevoked(Long userId, Long sessionId, AuthAuditActor actor,
                                                       OffsetDateTime occurredAt, String reason) {
        var event = managementSuccess("SESSION_REVOKED", "USER", userId, actor, occurredAt,
                Map.of("reason", reason, "revokedCount", 1));
        event.sessionId = sessionId;
        return event;
    }

    public static AuthAuditEventEntity loginFailed(
            Long userId, String username, LoginAuditContext context, OffsetDateTime occurredAt) {
        var event = new AuthAuditEventEntity();
        event.eventType = "LOGIN_FAILED";
        event.outcome = "FAILURE";
        event.requestId = context.requestId();
        event.occurredAt = occurredAt;
        if (userId != null) {
            event.targetType = "USER";
            event.targetId = userId.toString();
        }
        event.setLoginContext(username, null, context);
        return event;
    }

    public static AuthAuditEventEntity logoutSucceeded(
            Long userId, String username, Long sessionId, LoginAuditContext context, OffsetDateTime occurredAt) {
        var event = accountSuccess("LOGOUT", userId,
                new AuthAuditActor(userId.toString(), context.requestId()), occurredAt);
        event.setLoginContext(username, sessionId, context);
        return event;
    }

    private void setLoginContext(String username, Long sessionId, LoginAuditContext context) {
        this.loginName = username;
        this.sessionId = sessionId;
        this.sourceIp = context.sourceIp();
        if (context.userAgent() != null) {
            this.details = Map.of("userAgent", context.userAgent());
        }
    }

    private static AuthAuditEventEntity success(
            String eventType, String targetType, Long targetId, AuthAuditActor actor, OffsetDateTime occurredAt) {
        var event = new AuthAuditEventEntity();
        event.eventType = eventType;
        event.outcome = "SUCCESS";
        event.occurredAt = occurredAt;
        event.actorSubject = actor.subject();
        event.requestId = actor.requestId();
        event.targetType = targetType;
        event.targetId = targetId.toString();
        return event;
    }
}
