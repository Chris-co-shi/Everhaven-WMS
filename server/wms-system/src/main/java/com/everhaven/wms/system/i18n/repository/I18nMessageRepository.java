package com.everhaven.wms.system.i18n.repository;

import com.everhaven.wms.system.i18n.entity.I18nMessageEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.repository.Repository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * 持久化 WMS 的国际化消息定义。
 * 提供运行时译文批查、管理聚合快照和消息版本条件更新。
 * 所有读取返回投影，不依赖调用方持久化上下文中已加载的实体。仅暴露聚合创建和 CAS 写入命令，
 * 不提供普通实体保存、删除入口；写命令只由管理 Store 在工作单元内调用。
 */
public interface I18nMessageRepository extends Repository<I18nMessageEntity, Long> {
    @Query("""
            select e.messageKey as messageKey, e.context as context, e.enabled as enabled, e.revision as revision,
                   sourceLocale.localCode as sourceLocale, source.messageText as sourceText, target.messageText as targetText
            from I18nMessageEntity e
            left join LocaleEntity sourceLocale on sourceLocale.defaultLocale = true and sourceLocale.deleted = false
            left join LocaleEntity targetLocale on targetLocale.localCode = :targetLocale and targetLocale.deleted = false
            left join I18nTranslationEntity source on source.messageId = e.id and source.localeId = sourceLocale.id
            left join I18nTranslationEntity target on target.messageId = e.id and target.localeId = targetLocale.id
            where :keyword = ''
              or (:messageKeySearch is not false and locate(lower(:keyword), lower(e.messageKey)) > 0)
              or (:messageKeySearch is not true and (
                    locate(lower(:keyword), lower(e.context)) > 0
                    or locate(lower(:keyword), lower(source.messageText)) > 0
                    or locate(lower(:keyword), lower(target.messageText)) > 0))
            order by e.messageKey
            """)
    Page<MessageDirectoryRow> search(@Param("keyword") String keyword, @Param("targetLocale") String targetLocale,
                                     @Param("messageKeySearch") Boolean messageKeySearch, Pageable pageable);

    /** 分页投影同时读取源文案和所选语言的真实译文。 */
    interface MessageDirectoryRow extends MessageSummary {
        String getSourceLocale();
        String getSourceText();
        String getTargetText();
    }

    @Query("""
            select e.messageKey as messageKey, e.context as context, e.enabled as enabled, e.revision as revision
            from I18nMessageEntity e where e.messageKey = :messageKey
            """)
    Optional<MessageSummary> findMessageSummary(@Param("messageKey") String messageKey);

    @Query("""
            select e.messageKey as messageKey, e.context as context, e.enabled as enabled, e.revision as revision
            from I18nMessageEntity e where e.enabled = true
            """)
    List<MessageSummary> findEnabledMessageSummaries();

    boolean existsById(Long id);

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
