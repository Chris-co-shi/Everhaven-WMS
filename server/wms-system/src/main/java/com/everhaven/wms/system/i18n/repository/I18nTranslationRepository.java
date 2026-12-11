package com.everhaven.wms.system.i18n.repository;

import com.everhaven.wms.system.i18n.entity.I18nTranslationEntity;
import org.springframework.data.repository.Repository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

/**
 * 对 WMS 的国际化译文提供 JPA 持久化和精确查重。
 * 管理 Store 赢得消息 CAS 后，才能使用这里的写入操作。读取返回投影，
 * 已保存译文的更新与删除始终限定消息 ID，不暴露通用实体删除能力。
 */
public interface I18nTranslationRepository extends Repository<I18nTranslationEntity, Long> {
    /** 仅用于保存没有持久化主键的新译文；主键由 Hibernate 生成。 */
    I18nTranslationEntity save(I18nTranslationEntity translation);

    void flush();

    @Query("""
            SELECT t.id AS id, t.localeId AS localeId, t.messageText AS messageText
            FROM I18nTranslationEntity t
            WHERE t.messageId = :messageId
            """)
    List<StoredTranslation> findStoredTranslations(@Param("messageId") long messageId);

    @Modifying(flushAutomatically = true)
    @Query("""
            update I18nTranslationEntity t set t.messageText = :messageText
            where t.messageId = :messageId and t.id = :id
            """)
    int updateTranslationText(@Param("messageId") long messageId, @Param("id") long id,
                              @Param("messageText") String messageText);

    @Modifying(flushAutomatically = true)
    @Query("delete from I18nTranslationEntity t where t.messageId = :messageId and t.id in :ids")
    int deleteStoredTranslations(@Param("messageId") long messageId, @Param("ids") List<Long> ids);

    @Query(value = """
            SELECT m.message_key
            FROM i18n_translation t
            JOIN i18n_message m ON m.id = t.message_id
            JOIN i18n_locale l ON l.id = t.locale_id
            WHERE m.message_key <> :messageKey AND l.locale_code = :localeCode
              AND t.message_text COLLATE "C" = :messageText
            ORDER BY m.message_key
            """, nativeQuery = true)
    /**
     * 按同语言和精确文本列出其他消息键。
     * 结果用于提醒编辑者，译文内容可以被不同消息复用。
     */
    List<String> findDuplicateMessageKeys(@Param("messageKey") String messageKey,
                                          @Param("localeCode") String localeCode,
                                          @Param("messageText") String messageText);

    /**
     * 提供聚合保存时用于比较现存译文的投影。
     * 包含一条译文的 ID、语言 ID 和数据库中当前保存的文本。
     */
    interface StoredTranslation {
        long getId();

        long getLocaleId();

        String getMessageText();
    }
}
