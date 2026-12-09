package com.everhaven.wms.system.i18n.repository;

import com.everhaven.wms.system.i18n.entity.I18nMessageEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * 持久化 WMS 的国际化消息定义。
 * 提供运行时译文批查、管理聚合快照和消息版本条件更新。
 * 有版本的管理查询使用投影，避免依赖调用方持久化上下文中已加载的实体。
 */
public interface I18nMessageRepository extends JpaRepository<I18nMessageEntity, Long> {
    @Query("""
            select e from I18nMessageEntity e
            where locate(lower(:keyword), lower(concat(e.messageKey, ' ', coalesce(e.context, '')))) > 0
            order by e.messageKey
            """)
    Page<I18nMessageEntity> search(@Param("keyword") String keyword, Pageable pageable);

    Optional<I18nMessageEntity> findByMessageKey(String messageKey);

    /**
     * @deprecated 现有读取适配器的兼容入口，新调用按业务键使用 findByMessageKey。
     */
    @Deprecated
    default Optional<I18nMessageEntity> findById(String messageKey) {
        return findByMessageKey(messageKey);
    }

    List<I18nMessageEntity> findAllByEnabledTrue();

    @Query(value = """
            SELECT m.message_key AS "messageKey",
                   l.locale_code AS "localeCode",
                   t.message_text AS "messageText"
            FROM i18n_translation t
            JOIN i18n_message m ON m.id = t.message_id
            JOIN i18n_locale l ON l.id = t.locale_id
            WHERE l.enabled AND NOT l.deleted
              AND m.message_key IN (:messageKeys) AND l.locale_code IN (:localeCodes)
            """, nativeQuery = true)
    List<TranslationView> findTranslations(@Param("messageKeys") Collection<String> messageKeys,
                                           @Param("localeCodes") Collection<String> localeCodes);

    @Query(value = """
            SELECT m.message_key AS "messageKey", m.context, m.enable AS enabled, m.revision,
                   t.id AS "translationId", l.locale_code AS "localeCode", t.message_text AS "messageText"
            FROM i18n_message m
            LEFT JOIN i18n_translation t ON t.message_id = m.id
            LEFT JOIN i18n_locale l ON l.id = t.locale_id
            WHERE m.message_key = :messageKey
            """, nativeQuery = true)
    /**
     * 一次读取消息定义、版本及所有译文，让管理端得到同一查询快照。
     */
    List<AggregateRow> findAggregateRows(@Param("messageKey") String messageKey);

    @Query("""
            SELECT m.messageKey AS messageKey, m.context AS context, m.enabled AS enabled, m.revision AS revision
            FROM I18nMessageEntity m
            """)
    List<MessageSummary> findMessageSummaries();

    @Query("""
            SELECT m.id AS id, m.revision AS revision
            FROM I18nMessageEntity m
            WHERE m.messageKey = :messageKey
            """)
    Optional<MessageIdentity> findMessageIdentity(@Param("messageKey") String messageKey);

    @Modifying(flushAutomatically = true)
    @Query(value = """
            INSERT INTO i18n_message (id, message_key, context, enable, revision)
            VALUES (:id, :messageKey, :context, :enabled, :revision)
            ON CONFLICT (message_key) DO NOTHING
            """, nativeQuery = true)
    int insertNewMessage(@Param("id") long id, @Param("messageKey") String messageKey,
                         @Param("context") String context, @Param("enabled") boolean enabled,
                         @Param("revision") long revision);

    @Modifying(flushAutomatically = true)
    @Query(value = """
            UPDATE i18n_message
            SET context = :context, enable = :enabled, revision = revision + 1
            WHERE id = :id AND revision = :expectedRevision
            """, nativeQuery = true)
    /**
     * 仅在版本匹配时写入消息定义并推进版本。
     * 更新行数由管理存储用于判断是否赢得并发写入。
     */
    int advanceRevision(@Param("id") long id, @Param("expectedRevision") long expectedRevision,
                        @Param("context") String context, @Param("enabled") boolean enabled);

    /**
     * 提供条件写入所需的消息主键和当前聚合版本。
     */
    interface MessageIdentity {
        long getId();

        long getRevision();
    }

    /**
     * 用于管理列表和详情的消息定义投影，包含启用状态及聚合版本。
     */
    interface MessageSummary {
        String getMessageKey();

        String getContext();

        boolean getEnabled();

        long getRevision();
    }

    /**
     * 表示消息聚合联查的一行。
     * 消息暂无译文时，仍返回定义与版本，译文 ID 为空。
     */
    interface AggregateRow extends MessageSummary, TranslationView {
        Long getTranslationId();
    }

    /**
     * 运行时批量读取译文的投影。
     * 同时返回 Framework 用于解析的消息键、语言标签和模板文本。
     */
    interface TranslationView {
        String getMessageKey();

        String getLocaleCode();

        String getMessageText();
    }
}
