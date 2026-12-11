package com.everhaven.wms.i18n;

import cn.hutool.core.lang.Snowflake;
import com.everhaven.i18n.model.I18nMessage;
import com.everhaven.i18n.model.I18nMessageAggregate;
import com.everhaven.i18n.model.I18nTranslation;
import com.everhaven.i18n.model.Versioned;
import com.everhaven.i18n.store.I18nManagementStore;
import com.everhaven.i18n.store.I18nStoreContractException;
import com.everhaven.i18n.store.I18nStoreWriteException;
import com.everhaven.i18n.transaction.I18nUnitOfWorkContractException;
import com.everhaven.wms.system.i18n.entity.I18nTranslationEntity;
import com.everhaven.wms.system.i18n.repository.I18nMessageRepository;
import com.everhaven.wms.system.i18n.repository.I18nTranslationRepository;
import com.everhaven.wms.system.i18n.repository.LocaleRepository;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

import static com.everhaven.i18n.store.I18nStoreWriteException.Reason.DUPLICATE_KEY;
import static com.everhaven.i18n.store.I18nStoreWriteException.Reason.NOT_FOUND;
import static com.everhaven.i18n.store.I18nStoreWriteException.Reason.VERSION_CONFLICT;
import static com.everhaven.i18n.store.I18nStoreWriteException.Reason.VERSION_EXHAUSTED;

/**
 * 在事务中读取和保存 WMS 国际化消息聚合。
 * 管理读取包含停用消息及保留的历史译文。保存聚合时先条件更新消息版本，再同步对应的译文集合。
 * 实例只在创建它的工作单元回调期间使用。
 */
final class JpaI18nManagementStore implements I18nManagementStore {
    private static final long INITIAL_REVISION = 1;

    private final I18nMessageRepository messages;
    private final I18nTranslationRepository translations;
    private final LocaleRepository locales;
    private final Snowflake ids;
    private final boolean writable;
    private final Thread owner = Thread.currentThread();
    private boolean open = true;

    JpaI18nManagementStore(I18nMessageRepository messages, I18nTranslationRepository translations,
                          LocaleRepository locales, Snowflake ids, boolean writable) {
        this.messages = messages;
        this.translations = translations;
        this.locales = locales;
        this.ids = ids;
        this.writable = writable;
    }

    /**
     * 读取消息定义、全部译文及版本，供管理详情和编辑校验使用。
     */
    @Override
    public Optional<Versioned<I18nMessageAggregate>> findAggregate(String messageKey) {
        requireOpen();
        var rows = messages.findAggregateRows(messageKey);
        if (rows.isEmpty()) {
            return Optional.empty();
        }

        var message = rows.getFirst();
        var items = rows.stream().filter(row -> row.getTranslationId() != null).map(row -> {
            if (row.getLocaleCode() == null) {
                throw new I18nStoreContractException("译文引用了不存在的语言，译文 ID：" + row.getTranslationId());
            }
            return new I18nTranslation(row.getMessageKey(), row.getLocaleCode(), row.getMessageText());
        }).toList();
        return Optional.of(new Versioned<>(new I18nMessageAggregate(toMessage(message), items),
                message.getRevision()));
    }

    @Override
    public List<Versioned<I18nMessage>> findAllMessages() {
        requireOpen();
        return messages.findMessageSummaries().stream()
                .map(row -> new Versioned<>(toMessage(row), row.getRevision())).toList();
    }

    @Override
    public List<String> findDuplicateMessageKeys(String messageKey, String localeCode, String messageText) {
        requireOpen();
        return translations.findDuplicateMessageKeys(messageKey, localeCode, messageText);
    }

    /**
     * 创建新消息聚合，消息键冲突时由存储端拒绝。
     */
    @Override
    public Versioned<I18nMessageAggregate> create(I18nMessageAggregate aggregate) {
        requireWritable();
        var message = aggregate.message();
        long messageId = ids.nextId();
        if (messages.insertNewMessage(messageId, message.messageKey(), message.context(),
                message.enabled(), INITIAL_REVISION) == 0) {
            throw new I18nStoreWriteException(DUPLICATE_KEY);
        }
        if (!aggregate.translations().isEmpty()) {
            saveTranslations(messageId, aggregate.translations(), List.of());
        }
        return new Versioned<>(aggregate, INITIAL_REVISION);
    }

    /**
     * 比较并推进聚合版本，再按提交的完整快照同步译文。
     * 快照中缺失的旧译文会在当前事务内移除。
     */
    @Override
    public Versioned<I18nMessageAggregate> replace(I18nMessageAggregate aggregate, long expectedVersion) {
        requireWritable();
        var message = aggregate.message();
        var current = messages.findMessageIdentity(message.messageKey())
                .orElseThrow(() -> new I18nStoreWriteException(NOT_FOUND));
        if (current.getRevision() != expectedVersion) {
            throw new I18nStoreWriteException(VERSION_CONFLICT);
        }
        if (expectedVersion == Long.MAX_VALUE) {
            throw new I18nStoreWriteException(VERSION_EXHAUSTED);
        }
        long messageId = current.getId();
        if (messages.advanceRevision(messageId, expectedVersion, message.context(), message.enabled()) == 0) {
            throw new I18nStoreWriteException(messages.existsById(messageId) ? VERSION_CONFLICT : NOT_FOUND);
        }
        saveTranslations(messageId, aggregate.translations(), translations.findStoredTranslations(messageId));
        return new Versioned<>(aggregate, expectedVersion + 1);
    }

    private void saveTranslations(long messageId, List<I18nTranslation> desired,
                                  List<I18nTranslationRepository.StoredTranslation> stored) {
        // 用数据库投影比较文本，避免外层 JPA 事务已经加载的实体覆盖最新状态。
        var remaining = stored.stream()
                .collect(Collectors.toMap(I18nTranslationRepository.StoredTranslation::getLocaleId, Function.identity()));
        var localCodes = desired.stream().map(I18nTranslation::localeCode).toList();
        Map<String, LocaleRepository.LanguageRow> languages = localCodes.isEmpty() ? Map.of()
                : locales.findLanguageRows(localCodes).stream()
                        .collect(Collectors.toMap(LocaleRepository.LanguageRow::getLocalCode, Function.identity()));
        for (var item : desired) {
            var locale = languages.get(item.localeCode());
            if (locale == null) {
                throw new IllegalArgumentException("译文引用了不存在的语言：" + item.localeCode());
            }
            var row = remaining.remove(locale.getId());
            if (row != null && item.messageText().equals(row.getMessageText())) {
                continue;
            }
            if (locale.getDeleted()) {
                throw new IllegalArgumentException("不能保存已删除语言的译文：" + item.localeCode());
            }
            if (row == null) {
                translations.save(new I18nTranslationEntity(messageId, locale.getId(), item.messageText()));
            } else if (translations.updateTranslationText(messageId, row.getId(), item.messageText()) != 1) {
                throw new I18nStoreContractException("保存聚合时译文不存在，译文 ID：" + row.getId());
            }
        }
        if (!remaining.isEmpty()) {
            var removedIds = remaining.values().stream()
                    .map(I18nTranslationRepository.StoredTranslation::getId).toList();
            if (translations.deleteStoredTranslations(messageId, removedIds) != removedIds.size()) {
                throw new I18nStoreContractException("保存聚合时待删除译文数量不一致，消息 ID：" + messageId);
            }
        }
        translations.flush();
    }

    private static I18nMessage toMessage(I18nMessageRepository.MessageSummary row) {
        return new I18nMessage(row.getMessageKey(), row.getContext(), row.getEnabled());
    }

    void close() {
        open = false;
    }

    void requireWritable() {
        requireOpen();
        if (!writable) {
            throw new I18nUnitOfWorkContractException("WMS 译文管理查询只能读取");
        }
    }

    private void requireOpen() {
        if (Thread.currentThread() != owner || !open) {
            throw new I18nUnitOfWorkContractException("WMS 译文管理只能在当前工作单元内执行");
        }
    }
}
