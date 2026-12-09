package com.everhaven.wms.system.i18n.repository;

import com.everhaven.wms.system.i18n.entity.I18nTranslationEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/**
 * 对 WMS 的国际化译文提供 JPA 持久化和精确查重。
 * 管理聚合以消息 ID 查询其译文，查重时在同一语言下按完整文案查找其他消息键。
 */
public interface I18nTranslationRepository extends JpaRepository<I18nTranslationEntity, Long> {
    List<I18nTranslationEntity> findAllByMessageId(Long messageId);

    @Query("""
            SELECT t.id AS id, t.localeId AS localeId, t.messageText AS messageText
            FROM I18nTranslationEntity t
            WHERE t.messageId = :messageId
            """)
    List<StoredTranslation> findStoredTranslations(@Param("messageId") long messageId);

    @Modifying(flushAutomatically = true)
    @Query("UPDATE I18nTranslationEntity t SET t.messageText = :messageText WHERE t.id = :id")
    int updateTranslationText(@Param("id") long id, @Param("messageText") String messageText);

    Optional<I18nTranslationEntity> findByMessageIdAndLocaleId(Long messageId, Long localeId);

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
