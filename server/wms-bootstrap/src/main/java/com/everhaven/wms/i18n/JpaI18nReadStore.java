package com.everhaven.wms.i18n;

import com.everhaven.i18n.model.I18nMessage;
import com.everhaven.i18n.model.I18nTranslation;
import com.everhaven.i18n.store.I18nReadStore;
import com.everhaven.i18n.transaction.I18nUnitOfWorkContractException;
import com.everhaven.wms.system.i18n.entity.I18nMessageEntity;
import com.everhaven.wms.system.i18n.repository.I18nMessageRepository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * 为 Framework 的运行时解析提供 WMS 消息和译文。
 * 通过 JPA 查询消息启用状态并批量取出可用译文，再转换为 Framework 的值对象。
 * 读取能力限定在当前事务回调和调用线程内。
 */
final class JpaI18nReadStore implements I18nReadStore {
    private final I18nMessageRepository messages;
    private final Thread owner = Thread.currentThread();
    private boolean open = true;

    JpaI18nReadStore(I18nMessageRepository messages) {
        this.messages = messages;
    }

    @Override
    public Optional<I18nMessage> findMessage(String messageKey) {
        requireOpen();
        return messages.findByMessageKey(messageKey).map(JpaI18nReadStore::toMessage);
    }

    @Override
    public List<I18nMessage> findEnabledMessages() {
        requireOpen();
        return messages.findAllByEnabledTrue().stream().map(JpaI18nReadStore::toMessage).toList();
    }

    @Override
    public List<I18nTranslation> findTranslations(Collection<String> messageKeys, Collection<String> localeCodes) {
        requireOpen();
        if (messageKeys.isEmpty() || localeCodes.isEmpty()) {
            return List.of();
        }
        return messages.findTranslations(messageKeys, localeCodes).stream()
                // 历史库的 btrim 约束未排除仅含制表符等空白的译文，运行时按缺失处理。
                .filter(row -> row.getMessageText() != null && !row.getMessageText().isBlank())
                .map(row -> new I18nTranslation(row.getMessageKey(), row.getLocaleCode(), row.getMessageText()))
                .toList();
    }

    private static I18nMessage toMessage(I18nMessageEntity entity) {
        return new I18nMessage(entity.getMessageKey(), entity.getContext(), entity.isEnabled());
    }

    void close() {
        open = false;
    }

    private void requireOpen() {
        if (Thread.currentThread() != owner || !open) {
            throw new I18nUnitOfWorkContractException("WMS 译文读取仅能在当前工作单元内执行");
        }
    }
}
