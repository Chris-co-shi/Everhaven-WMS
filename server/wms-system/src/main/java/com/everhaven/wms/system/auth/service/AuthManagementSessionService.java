package com.everhaven.wms.system.auth.service;

import com.everhaven.core.entity.PageQuery;
import com.everhaven.core.entity.PageResult;
import com.everhaven.wms.common.error.WmsException;
import com.everhaven.wms.common.error.WmsFieldException;
import com.everhaven.wms.system.auth.dto.AuthManagementSessionModels.Filter;
import com.everhaven.wms.system.auth.dto.AuthManagementSessionModels.Revocation;
import com.everhaven.wms.system.auth.dto.AuthManagementSessionModels.Session;
import com.everhaven.wms.system.auth.dto.AuthManagementSessionModels.Status;
import com.everhaven.wms.system.auth.entity.AuthAuditEventEntity;
import com.everhaven.wms.system.auth.entity.AuthSessionEntity;
import com.everhaven.wms.system.auth.repository.AuthAuditEventRepository;
import com.everhaven.wms.system.auth.repository.AuthGlobalPermissionRepository;
import com.everhaven.wms.system.auth.repository.AuthSessionRepository;
import com.everhaven.wms.system.auth.repository.AuthUserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import static com.everhaven.wms.system.auth.error.AuthAccountErrorCode.ACCOUNT_NOT_FOUND;
import static com.everhaven.wms.system.auth.error.AuthManagementSessionErrorCode.COMMAND_CONFLICT;
import static com.everhaven.wms.system.auth.error.AuthManagementSessionErrorCode.COMMAND_NOT_FOUND;
import static com.everhaven.wms.system.auth.error.AuthManagementSessionErrorCode.INVALID_REVOCATION;
import static com.everhaven.wms.system.auth.error.AuthManagementSessionErrorCode.SESSION_NOT_FOUND;

/** 按账号查询和撤销会话。撤销、影响范围和审计在同一事务内确定。 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuthManagementSessionService {
    public static final String READ = "auth:session:read";
    public static final String REVOKE = "auth:session:revoke";
    public static final String REVOKE_ALL = "auth:session:revoke-all";

    private final AuthSessionRepository sessions;
    private final AuthUserRepository users;
    private final AuthGlobalPermissionRepository permissions;
    private final AuthAdministratorGuard administrators;
    private final AuthSecurityAuditService audit;
    private final AuthAuditEventRepository events;

    public PageResult<Session> page(long userId, long actor, PageQuery<Filter> query) {
        authorize(READ, userId, actor);
        if (!users.existsById(userId)) {
            throw new WmsException(ACCOUNT_NOT_FOUND);
        }
        query.validateLimits(100, Integer.MAX_VALUE);
        var filter = query.params() == null ? null : query.params().status();
        var now = OffsetDateTime.now(ZoneOffset.UTC);
        var request = PageRequest.of((int) (query.pageNo() - 1), (int) query.pageSize(),
                Sort.by(Sort.Direction.DESC, "createdAt", "id"));
        var rows = sessions.findSessions(userId, filter == null ? null : filter.name(), now, request);
        var logins = new HashMap<Long, AuthAuditEventEntity>();
        if (rows.hasContent()) {
            events.findSessionLogins(Long.toString(userId), rows.stream().map(AuthSessionEntity::getId).toList())
                    .forEach(event -> logins.putIfAbsent(event.getSessionId(), event));
        }
        var page = rows.map(session -> view(session, now, logins.get(session.getId())));
        return new PageResult<>(page.getContent(), query.pageNo(), page.getSize(),
                page.getTotalElements(), page.getTotalPages());
    }

    @Transactional
    public Revocation revoke(long userId, long sessionId, long actor, String reason) {
        String normalized = reason(reason);
        lockTarget(REVOKE, userId, actor);
        var session = sessions.findForUpdate(sessionId).filter(row -> row.getUserId().equals(userId))
                .orElseThrow(() -> new WmsException(SESSION_NOT_FOUND));
        var now = OffsetDateTime.now(ZoneOffset.UTC);
        boolean changed = session.revokeByAdministrator(Long.toString(actor), now);
        if (changed) {
            audit.recordSessionRevocation(userId, sessionId, Long.toString(actor), now, normalized);
        }
        return new Revocation(changed ? 1 : 0, now);
    }

    @Transactional
    public Revocation revokeAll(long userId, long actor, UUID commandId, String reason) {
        if (commandId == null) {
            throw new WmsException(INVALID_REVOCATION);
        }
        String normalized = reason(reason);
        lockTarget(REVOKE_ALL, userId, actor);
        String operator = Long.toString(actor);
        var previous = events.findSessionRevocationCommand(operator, Long.toString(userId), commandId.toString());
        if (previous.isPresent()) {
            var event = previous.get();
            if (!normalized.equals(event.getDetails().get("reason"))) {
                throw new WmsException(COMMAND_CONFLICT);
            }
            return result(event);
        }

        var now = OffsetDateTime.now(ZoneOffset.UTC).truncatedTo(ChronoUnit.MICROS);
        int changed = sessions.revokeActiveForUser(userId, operator, "ADMIN_REVOKED", now);
        audit.recordManagementSuccess("SESSIONS_REVOKED", "USER", userId, operator, now, Map.of(
                "commandId", commandId.toString(), "reason", normalized, "revokedCount", changed));
        return new Revocation(changed, now);
    }

    public Revocation findRevocation(long userId, long actor, UUID commandId) {
        authorize(REVOKE_ALL, userId, actor);
        return events.findSessionRevocationCommand(Long.toString(actor), Long.toString(userId), commandId.toString())
                .map(AuthManagementSessionService::result)
                .orElseThrow(() -> new WmsException(COMMAND_NOT_FOUND));
    }

    /** 管理写锁内复查权限，再与登录共享目标账号行锁。 */
    private void lockTarget(String action, long userId, long actor) {
        administrators.lock();
        authorize(action, userId, actor);
        users.findForUpdate(userId).orElseThrow(() -> new WmsException(ACCOUNT_NOT_FOUND));
    }

    private void authorize(String action, long userId, long actor) {
        if (!permissions.hasPermission(actor, action)) {
            throw new AccessDeniedException("会话管理权限不足");
        }
        administrators.protectSystemAdministratorAccount(userId, Long.toString(actor));
    }

    private static String reason(String reason) {
        if (reason == null || reason.isBlank() || reason.strip().length() > 256) {
            throw new WmsFieldException(INVALID_REVOCATION, "reason");
        }
        return reason.strip();
    }

    private static Session view(AuthSessionEntity row, OffsetDateTime now, AuthAuditEventEntity login) {
        Status status = row.getRevokedAt() != null ? Status.ENDED
                : row.getExpiresAt().isAfter(now) ? Status.ACTIVE : Status.EXPIRED;
        var ip = login == null ? null : login.getSourceIp();
        var client = login == null ? null : login.getDetails().get("userAgent");
        return new Session(row.getId().toString(), row.getCreatedAt(), row.getExpiresAt(), row.getRevokedAt(),
                status, ip == null ? null : ip.getHostAddress(), client instanceof String agent ? agent : null);
    }

    private static Revocation result(AuthAuditEventEntity event) {
        return new Revocation(((Number) event.getDetails().get("revokedCount")).intValue(), event.getOccurredAt());
    }
}
