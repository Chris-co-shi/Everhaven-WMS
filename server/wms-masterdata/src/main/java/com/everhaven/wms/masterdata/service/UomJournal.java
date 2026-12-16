package com.everhaven.wms.masterdata.service;

import com.everhaven.core.entity.PageQuery;
import com.everhaven.core.entity.PageResult;
import com.everhaven.wms.common.error.WmsException;
import com.everhaven.wms.common.web.RequestCorrelation;
import com.everhaven.wms.masterdata.model.UomAction;
import com.everhaven.wms.masterdata.dto.UomOperations.CatalogSnapshot;
import com.everhaven.wms.masterdata.dto.UomOperations.CommandResult;
import com.everhaven.wms.masterdata.dto.UomOperations.HistoryEntry;
import com.everhaven.wms.masterdata.dto.UomOperations.HistoryFilter;
import com.everhaven.wms.masterdata.model.UomObjectType;
import com.everhaven.wms.masterdata.entity.UomChangeEvent;
import com.everhaven.wms.masterdata.repository.UomChangeEventRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import tools.jackson.databind.json.JsonMapper;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Supplier;

import static com.everhaven.wms.masterdata.error.MasterdataErrorCode.MD_COMMAND_CONFLICT;
import static com.everhaven.wms.masterdata.error.MasterdataErrorCode.MD_COMMAND_NOT_FOUND;

/** 计量目录命令的事务边界，原子提交业务、历史和成功回执。 */
@Slf4j
@Service
public class UomJournal {
    private static final String SUCCESS = "success";

    private final UomChangeEventRepository events;
    private final TransactionTemplate transaction;
    private final JsonMapper json;

    public UomJournal(UomChangeEventRepository events, PlatformTransactionManager manager, JsonMapper json) {
        this.events = events;
        this.transaction = new TransactionTemplate(manager);
        this.json = json;
    }

    /** @param objectId 档案 ID
     * @param before 领域档案的变更前投影
     * @param after 领域档案的变更后投影
     * @param response 根据领域事件 ID 构造业务回执 */
    public record Change<T>(Long objectId, CatalogSnapshot before, CatalogSnapshot after, Function<String, T> response) {}

    /**
     * 在根行锁前取得请求锁。同键重试返回初始回执，业务或审计失败时整体回滚。
     * 授权由入口先校验，失败事件只在原事务已回滚后补记稳定错误码。
     */
    public <T> T execute(String actor, UomObjectType type, UomAction action, Long objectId, UUID requestId,
                         Object payload, String reason, Class<T> responseType, Supplier<Change<T>> write) {
        UUID correlation = UUID.fromString(RequestCorrelation.currentId());
        UUID key = requestId == null ? correlation : requestId;
        String hash = hash(List.of(objectId == null ? 0L : objectId, payload));
        try {
            return transaction.execute(status -> {
                if (requestId != null) {
                    events.lockReceipt(actor + ":" + type + ":" + action + ":" + key);
                    var replay = events.findByActorIdAndObjectTypeAndActionAndRequestIdAndResult(
                            actor, type, action, key, SUCCESS);
                    if (replay.isPresent()) {
                        var original = replay.get();
                        if (!hash.equals(original.getPayloadHash())) throw new WmsException(MD_COMMAND_CONFLICT);
                        return json.readValue(original.getResponseData(), responseType);
                    }
                }
                var change = write.get();
                var event = events.save(new UomChangeEvent(type, change.objectId(), actor, action, reason,
                        change.before() == null ? null : json.writeValueAsString(change.before()),
                        change.after() == null ? null : json.writeValueAsString(change.after()),
                        SUCCESS, key, correlation, hash));
                var response = change.response().apply(event.getId().toString());
                event.completeReceipt(json.writeValueAsString(response));
                return response;
            });
        } catch (RuntimeException failure) {
            String code = failure instanceof WmsException business ? business.errorCode().code() : "COMMAND_FAILED";
            try {
                transaction.executeWithoutResult(status -> events.save(new UomChangeEvent(type, objectId, actor,
                        action, null, null, null, code, key, correlation, null)));
            } catch (RuntimeException auditFailure) {
                failure.addSuppressed(auditFailure);
                log.error("计量目录失败事件无法保存，问题编号 {}", correlation, auditFailure);
            }
            throw failure;
        }
    }

    @Transactional(readOnly = true)
    public PageResult<HistoryEntry> history(UomObjectType type, long objectId, PageQuery<HistoryFilter> query) {
        query.validateLimits(100, Integer.MAX_VALUE);
        var filter = query.params();
        var sort = Sort.by(Sort.Direction.DESC, "occurredAt", "id");
        var pageable = PageRequest.of((int) (query.pageNo() - 1), (int) query.pageSize(), sort);
        var to = filter == null ? null : filter.to();
        var page = events.history(type, objectId, filter == null ? null : filter.action(),
                filter == null ? null : filter.from(),
                to == null ? OffsetDateTime.of(9999, 1, 1, 0, 0, 0, 0, ZoneOffset.UTC) : to, pageable)
                .map(event -> new HistoryEntry(event.getId().toString(), event.getObjectType(),
                        event.getObjectId().toString(), event.getActorId(), event.getOccurredAt(), event.getAction(),
                        event.getReason(), readSnapshot(event.getBeforeData()), readSnapshot(event.getAfterData()), event.getResult(),
                        event.getRequestId(), event.getCorrelationId()));
        return new PageResult<>(page.getContent(), query.pageNo(), page.getSize(),
                page.getTotalElements(), page.getTotalPages());
    }

    @Transactional(readOnly = true)
    public CommandResult receipt(String actor, UomObjectType type, UomAction action, UUID requestId) {
        var event = events.findByActorIdAndObjectTypeAndActionAndRequestIdAndResult(actor, type, action, requestId, SUCCESS)
                .orElseThrow(() -> new WmsException(MD_COMMAND_NOT_FOUND));
        return new CommandResult(requestId, event.getId().toString(), event.getObjectId().toString(),
                action, event.getResult());
    }

    private CatalogSnapshot readSnapshot(String value) {
        return value == null ? null : json.readValue(value, CatalogSnapshot.class);
    }

    private String hash(Object payload) {
        try {
            byte[] encoded = json.writeValueAsBytes(payload);
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(encoded));
        } catch (NoSuchAlgorithmException unavailable) {
            throw new IllegalStateException(unavailable);
        }
    }
}
