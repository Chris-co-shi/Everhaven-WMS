package com.everhaven.wms.system.auth.service;

import com.everhaven.core.entity.PageQuery;
import com.everhaven.core.entity.PageResult;
import com.everhaven.wms.common.error.WmsException;
import com.everhaven.wms.system.auth.model.AuthAuditActor;
import com.everhaven.wms.system.auth.dto.AuthSecurityAuditModels.Entry;
import com.everhaven.wms.system.auth.dto.AuthSecurityAuditModels.Filter;
import com.everhaven.wms.system.auth.entity.AuthAuditEventEntity;
import com.everhaven.wms.system.auth.repository.AuthAuditEventRepository;
import com.everhaven.wms.system.auth.repository.AuthRoleRepository;
import com.everhaven.wms.system.auth.repository.AuthUserRepository;
import com.everhaven.wms.system.i18n.repository.I18nMessageRepository;
import com.everhaven.wms.system.i18n.repository.LocaleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static com.everhaven.wms.system.auth.error.AuthLoginAuditErrorCode.INVALID_FILTER;

/**
 * 持久化管理拒绝事件，并分页查询授权变更及拒绝记录。
 */
@Service
@RequiredArgsConstructor
public class AuthSecurityAuditService {

    private final AuthAuditEventRepository audit;
    private final AuthUserRepository users;
    private final AuthRoleRepository roles;
    private final I18nMessageRepository messages;
    private final LocaleRepository locales;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordDenied(String actor, String method, String route) {
        audit.save(AuthAuditEventEntity.adminDenied(AuthAuditActor.current(actor),
                OffsetDateTime.now(ZoneOffset.UTC), method, route));
    }

    /** 关键成功审计必须加入现有业务事务，写入失败时调用方一并回滚。 */
    @Transactional(propagation = Propagation.MANDATORY)
    public void recordManagementSuccess(String event, String targetType, Long targetId, String actor,
                                        OffsetDateTime occurredAt, Map<String, Object> details) {
        audit.save(AuthAuditEventEntity.managementSuccess(event, targetType, targetId,
                AuthAuditActor.current(actor), occurredAt, details));
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void recordSessionRevocation(long userId, long sessionId, String actor, OffsetDateTime occurredAt, String reason) {
        audit.save(AuthAuditEventEntity.sessionRevoked(userId, sessionId, AuthAuditActor.current(actor), occurredAt, reason));
    }

    @Transactional(readOnly = true)
    public PageResult<Entry> page(PageQuery<Filter> query) {
        return page(query, false, null);
    }

    @Transactional(readOnly = true)
    public PageResult<Entry> managementPage(PageQuery<Filter> query, String eventType) {
        if (eventType != null && !eventType.matches("[A-Z][A-Z0-9_]{0,63}")) {
            throw new WmsException(INVALID_FILTER);
        }
        return page(query, true, eventType);
    }

    private PageResult<Entry> page(PageQuery<Filter> query, boolean management, String eventType) {
        query.validateLimits(100, Integer.MAX_VALUE);
        var filter = query.params() == null ? new Filter(null, null, null) : query.params();
        if ((filter.actorId() != null && filter.actorId() <= 0)
                || (filter.from() != null && filter.to() != null && !filter.from().isBefore(filter.to()))) {
            throw new WmsException(INVALID_FILTER);
        }
        var pageable = PageRequest.of((int) (query.pageNo() - 1), (int) query.pageSize(),
                Sort.by(Sort.Direction.DESC, "occurredAt", "id"));
        String actor = filter.actorId() == null ? null : filter.actorId().toString();
        var events = audit.findManagementEvents(management, eventType, actor, filter.from(), filter.to(), pageable);
        Set<Long> userIds = new HashSet<>();
        Set<Long> roleIds = new HashSet<>();
        Set<String> messageKeys = new HashSet<>();
        for (var event : events) {
            addId(userIds, event.getActorSubject());
            if ("USER".equals(event.getTargetType())) addId(userIds, event.getTargetId());
            if ("ROLE".equals(event.getTargetType())) addId(roleIds, event.getTargetId());
            addId(roleIds, event.getDetails().get("roleId"));
            if (event.getDetails().get("messageKey") instanceof String key) messageKeys.add(key);
        }
        var userNames = users.findAllById(userIds).stream().collect(Collectors.toMap(
                user -> user.getId().toString(), user -> user.getUsername()));
        var roleNames = roles.findAllById(roleIds).stream().collect(Collectors.toMap(
                role -> role.getId().toString(), role -> role.getName() + " (" + role.getCode() + ")"));
        var messageNames = messageNames(messageKeys);
        var page = events.map(e -> new Entry(e.getId().toString(), e.getEventType(), e.getOutcome(),
                e.getOccurredAt(), e.getActorSubject(), e.getTargetType(), e.getTargetId(), e.getRequestId(),
                e.getDetails(), label(userNames, e.getActorSubject()),
                targetLabel(e, userNames, roleNames, messageNames),
                label(roleNames, e.getDetails().get("roleId")), e.getSessionId() == null ? null : e.getSessionId().toString()));
        return new PageResult<>(page.getContent(), query.pageNo(), page.getSize(), page.getTotalElements(),
                page.getTotalPages());
    }

    private static String label(Map<String, String> names, Object id) {
        return id == null ? null : names.get(id.toString());
    }

    private Map<String, String> messageNames(Set<String> keys) {
        if (keys.isEmpty()) return Map.of();
        return locales.findByDefaultLocaleTrue()
                .map(locale -> messages.findTranslations(keys, Set.of(locale.getLocalCode())).stream()
                        .collect(Collectors.toMap(I18nMessageRepository.TranslationView::getMessageKey,
                                I18nMessageRepository.TranslationView::getMessageText)))
                .orElseGet(Map::of);
    }

    private static String targetLabel(AuthAuditEventEntity event, Map<String, String> users,
                                      Map<String, String> roles, Map<String, String> messages) {
        return switch (event.getTargetType() == null ? "" : event.getTargetType()) {
            case "USER" -> label(users, event.getTargetId());
            case "ROLE" -> label(roles, event.getTargetId());
            case "I18N_MESSAGE" -> label(messages, event.getDetails().get("messageKey"));
            default -> null;
        };
    }

    private static void addId(Set<Long> ids, Object value) {
        // 历史事件也包含终端来源等非账号标识，始终保留原始事件。
        if (value == null || !value.toString().matches("[1-9][0-9]{0,18}")) return;
        try {
            ids.add(Long.parseLong(value.toString()));
        } catch (NumberFormatException ignored) {
            // 超出账号主键范围的历史标识仅用于追溯。
        }
    }
}
