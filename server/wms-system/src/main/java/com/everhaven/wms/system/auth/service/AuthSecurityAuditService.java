package com.everhaven.wms.system.auth.service;

import com.everhaven.core.entity.PageQuery;
import com.everhaven.core.entity.PageResult;
import com.everhaven.wms.common.error.WmsException;
import com.everhaven.wms.system.auth.model.AuthAuditActor;
import com.everhaven.wms.system.auth.dto.AuthSecurityAuditModels.Entry;
import com.everhaven.wms.system.auth.dto.AuthSecurityAuditModels.Filter;
import com.everhaven.wms.system.auth.entity.AuthAuditEventEntity;
import com.everhaven.wms.system.auth.repository.AuthAuditEventRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;

import static com.everhaven.wms.system.auth.error.AuthLoginAuditErrorCode.INVALID_FILTER;

/**
 * 持久化管理拒绝事件，并分页查询授权变更及拒绝记录。
 */
@Service
@RequiredArgsConstructor
public class AuthSecurityAuditService {

    private final AuthAuditEventRepository audit;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordDenied(String actor, String method, String route) {
        audit.save(AuthAuditEventEntity.adminDenied(AuthAuditActor.current(actor),
                OffsetDateTime.now(ZoneOffset.UTC), method, route));
    }

    @Transactional(readOnly = true)
    public PageResult<Entry> page(PageQuery<Filter> query) {
        query.validateLimits(100, Integer.MAX_VALUE);
        var filter = query.params() == null ? new Filter(null, null, null) : query.params();
        if ((filter.actorId() != null && filter.actorId() <= 0)
                || (filter.from() != null && filter.to() != null && !filter.from().isBefore(filter.to()))) {
            throw new WmsException(INVALID_FILTER);
        }
        var pageable = PageRequest.of((int) (query.pageNo() - 1), (int) query.pageSize(),
                Sort.by(Sort.Direction.DESC, "occurredAt", "id"));
        String actor = filter.actorId() == null ? null : filter.actorId().toString();
        var page = audit.findAuthorizationHistory(actor, filter.from(), filter.to(), pageable)
                .map(e -> new Entry(e.getId().toString(), e.getEventType(), e.getOutcome(), e.getOccurredAt(),
                        e.getActorSubject(), e.getTargetType(), e.getTargetId(), e.getRequestId(), e.getDetails()));
        return new PageResult<>(page.getContent(), query.pageNo(), page.getSize(), page.getTotalElements(),
                page.getTotalPages());
    }
}
