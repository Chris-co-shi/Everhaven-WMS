package com.everhaven.wms.system.auth.service;

import com.everhaven.core.entity.PageQuery;
import com.everhaven.core.entity.PageResult;
import com.everhaven.wms.common.error.WmsException;
import com.everhaven.wms.system.auth.model.LoginAuditContext;
import com.everhaven.wms.system.auth.dto.AuthLoginAuditModels.Entry;
import com.everhaven.wms.system.auth.dto.AuthLoginAuditModels.Filter;
import com.everhaven.wms.system.auth.entity.AuthAuditEventEntity;
import com.everhaven.wms.system.auth.entity.AuthUserEntity;
import com.everhaven.wms.system.auth.repository.AuthAuditEventRepository;
import com.everhaven.wms.system.auth.repository.AuthUserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.InetAddress;
import java.time.OffsetDateTime;
import java.util.StringJoiner;
import java.time.ZoneOffset;
import java.util.Locale;

import static com.everhaven.wms.system.auth.error.AuthLoginAuditErrorCode.INVALID_FILTER;

/**
 * 写入登录失败事件并查询持久化的登录历史。
 */
@Service
@RequiredArgsConstructor
public class AuthLoginAuditService {

    private final AuthAuditEventRepository audit;
    private final AuthUserRepository users;

    /**
     * 登录事务已经结束后记录失败，避免失败事件随原事务回滚。
     */
    @Transactional
    public void recordFailure(String submittedUsername, LoginAuditContext context) {
        String username = AuthUserEntity.normalizeUsername(submittedUsername);
        if (username.isEmpty() || username.length() > AuthUserEntity.USERNAME_MAX_LENGTH) {
            audit.save(AuthAuditEventEntity.loginFailed(null, null, context, OffsetDateTime.now(ZoneOffset.UTC)));
            return;
        }
        Long userId = users.findIdByUsername(username).orElse(null);
        audit.save(AuthAuditEventEntity.loginFailed(userId, username, context, OffsetDateTime.now(ZoneOffset.UTC)));
    }

    @Transactional
    public void recordLimited(String submittedUsername, LoginAuditContext context) {
        String username = AuthUserEntity.normalizeUsername(submittedUsername);
        boolean identifiable = !username.isEmpty() && username.length() <= AuthUserEntity.USERNAME_MAX_LENGTH;
        Long userId = identifiable ? users.findIdByUsername(username).orElse(null) : null;
        audit.save(AuthAuditEventEntity.loginLimited(userId, identifiable ? username : null,
                context, OffsetDateTime.now(ZoneOffset.UTC)));
    }

    @Transactional(readOnly = true)
    public PageResult<Entry> page(PageQuery<Filter> query) {
        query.validateLimits(100, Integer.MAX_VALUE);
        var filter = query.params() == null ? new Filter(null, null, null, null, null) : query.params();
        String username = AuthUserEntity.normalizeUsername(filter.username());
        String outcome = filter.outcome() == null ? "" : filter.outcome().strip().toUpperCase(Locale.ROOT);
        if ((filter.userId() != null && filter.userId() <= 0) || username.length() > AuthUserEntity.USERNAME_MAX_LENGTH
                || (!outcome.isEmpty() && !"SUCCESS".equals(outcome) && !"FAILURE".equals(outcome))
                || (filter.from() != null && filter.to() != null && !filter.from().isBefore(filter.to()))) {
            throw new WmsException(INVALID_FILTER);
        }
        var pageable = PageRequest.of((int) (query.pageNo() - 1), (int) query.pageSize(),
                Sort.by(Sort.Direction.DESC, "occurredAt", "id"));
        var page = audit.findLoginHistory(
                filter.userId() == null ? null : filter.userId().toString(), username.isEmpty() ? null : username,
                filter.from(), filter.to(), outcome.isEmpty() ? null : outcome, pageable).map(AuthLoginAuditService::entry);
        return new PageResult<>(page.getContent(), query.pageNo(), page.getSize(), page.getTotalElements(),
                page.getTotalPages());
    }

    private static String maskedSource(InetAddress source) {
        if (source == null) return null;
        byte[] address = source.getAddress();
        if (address.length == 4) {
            return Byte.toUnsignedInt(address[0]) + "." + Byte.toUnsignedInt(address[1]) + "."
                    + Byte.toUnsignedInt(address[2]) + ".0/24";
        }
        var prefix = new StringJoiner(":");
        for (int i = 0; i < 8; i += 2) {
            prefix.add(Integer.toHexString(Byte.toUnsignedInt(address[i]) * 256 + Byte.toUnsignedInt(address[i + 1])));
        }
        return prefix + "::/64";
    }

    private static Entry entry(AuthAuditEventEntity event) {
        return new Entry(event.getId().toString(), event.getEventType(), event.getOutcome(), event.getOccurredAt(),
                event.getTargetId(), event.getLoginName(), event.getSessionId() == null ? null : event.getSessionId().toString(),
                maskedSource(event.getSourceIp()),
                event.getDetails().get("userAgent") instanceof String userAgent ? userAgent : null, event.getRequestId());
    }
}
