package com.everhaven.wms.system.i18n.service;

import com.everhaven.i18n.management.I18nManagementService;
import com.everhaven.i18n.validation.I18nRules;
import com.everhaven.wms.common.error.WmsException;
import com.everhaven.wms.system.auth.repository.AuthGlobalPermissionRepository;
import com.everhaven.wms.system.auth.service.AuthSecurityAuditService;
import com.everhaven.wms.system.i18n.dto.I18nManagementRequests.CreateMessage;
import com.everhaven.wms.system.i18n.dto.I18nManagementRequests.UpdateMessage;
import com.everhaven.wms.system.i18n.dto.I18nManagementResponses.MessageDetail;
import com.everhaven.wms.system.i18n.repository.I18nMessageRepository;
import com.everhaven.wms.system.i18n.repository.I18nStandardTranslationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Map;

import static com.everhaven.wms.system.i18n.error.SystemErrorCode.STANDARD_TRANSLATION_MISSING;
import static com.everhaven.wms.system.i18n.error.SystemErrorCode.STANDARD_TRANSLATION_PLACEHOLDERS;

/** 在 WMS 事务中结合标准文案、Framework 聚合写入和关键操作审计。 */
@Service
@RequiredArgsConstructor
@Transactional(isolation = Isolation.READ_COMMITTED)
public class I18nManagementWrites {
    private final I18nManagementService service;
    private final I18nMessageRepository messages;
    private final I18nStandardTranslationRepository standard;
    private final AuthGlobalPermissionRepository permissions;
    private final AuthSecurityAuditService audit;

    public MessageDetail create(CreateMessage request, long actor) {
        var result = MessageDetail.from(service.createMessage(request.messageKey(), request.context(), request.enabled()));
        record("I18N_MESSAGE_CREATED", result.messageKey(), actor, Map.of("enabled", result.enabled()));
        return result;
    }

    public MessageDetail update(String key, UpdateMessage request, long actor) {
        var result = MessageDetail.from(service.updateMessage(key, request.context(), request.enabled(), request.expectedVersion()));
        record("I18N_MESSAGE_UPDATED", key, actor, Map.of("enabled", result.enabled(), "version", Long.toString(result.version())));
        return result;
    }

    public MessageDetail saveTranslation(String key, String locale, String text, long version, long actor) {
        return writeTranslation(key, locale, text, version, actor, "I18N_TRANSLATION_SAVED");
    }

    public MessageDetail restoreTranslation(String key, String locale, long version, long actor) {
        var sample = standard.findByMessageKeyAndLocaleCode(key, locale)
                .orElseThrow(() -> new WmsException(STANDARD_TRANSLATION_MISSING));
        return writeTranslation(key, locale, sample.getMessageText(), version, actor, "I18N_TRANSLATION_RESTORED");
    }

    private MessageDetail writeTranslation(String key, String locale, String text, long version, long actor, String event) {
        if (!permissions.hasPermission(actor, "i18n:message:write")
                && !messages.findMessageSummary(key).map(I18nMessageRepository.MessageSummary::getEnabled).orElse(false)) {
            throw new AccessDeniedException("普通翻译只能维护已启用的产品消息");
        }
        var expected = standard.findFirstByMessageKeyOrderByLocaleCode(key);
        if (expected.isPresent()
                && !I18nRules.placeholders(expected.get().getMessageText()).equals(I18nRules.placeholders(text))) {
            throw new WmsException(STANDARD_TRANSLATION_PLACEHOLDERS);
        }
        var result = MessageDetail.from(service.saveTranslation(key, locale, text, version));
        record(event, key, actor, Map.of("locale", locale, "version", Long.toString(result.version())));
        return result;
    }

    private void record(String event, String key, long actor, Map<String, Object> details) {
        long id = messages.findMessageIdentity(key).orElseThrow().getId();
        var audited = new java.util.LinkedHashMap<>(details);
        audited.put("messageKey", key);
        audit.recordManagementSuccess(event, "I18N_MESSAGE", id, Long.toString(actor), OffsetDateTime.now(ZoneOffset.UTC), audited);
    }
}
