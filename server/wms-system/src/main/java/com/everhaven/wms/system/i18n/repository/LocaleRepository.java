package com.everhaven.wms.system.i18n.repository;

import com.everhaven.wms.system.i18n.entity.LocaleEntity;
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
 * 对 WMS 语言目录提供 JPA 查询与持久化能力。
 * 通过按用途定义的查询区分管理可见记录、运行时可用语言以及默认语言。
 * 管理写入使用事务内表锁协调默认语言初始化和切换。
 *
 * @author 史偕成
 * @date 2026/12/07 09:47
 */
public interface LocaleRepository extends JpaRepository<LocaleEntity, Long> {
    @Query("""
            select e from LocaleEntity e
            where e.deleted = false and locate(lower(:keyword), lower(concat(e.localCode, ' ', e.displayName, ' ', e.nativeName))) > 0
            order by e.sortOrder, e.localCode
            """)
    Page<LocaleEntity> search(@Param("keyword") String keyword, Pageable pageable);


    List<LocaleEntity> findAllByDeletedFalseOrderBySortOrderAscLocalCodeAsc();

    Optional<LocaleEntity> findByIdAndDeletedFalse(Long id);

    Optional<LocaleEntity> findByDefaultLocaleTrue();

    Optional<LocaleEntity> findByLocalCodeAndEnabledTrueAndDeletedFalse(String localCode);

    @Query("""
            select count(distinct message.messageKey)
            from I18nTranslationEntity translation, I18nMessageEntity message
            where translation.localeId = :localeId and message.id = translation.messageId and message.enabled = true
              and message.messageKey in :keys and length(trim(translation.messageText)) > 0
            """)
    long countCriticalTranslations(@Param("localeId") long localeId, @Param("keys") Collection<String> keys);

    /**
     * 在当前 PostgreSQL 事务内串行化语言目录写入。
     * 锁在事务结束时释放，以覆盖语言目录为空时的首次默认语言初始化。
     */
    @Modifying
    @Query(value = "LOCK TABLE i18n_locale IN SHARE ROW EXCLUSIVE MODE", nativeQuery = true)
    void lockForManagementWrite();

    Boolean existsByLocalCode(String localCode);

    boolean existsByLocalCodeAndDeletedFalse(String localCode);

    @Query("""
            SELECT l.id AS id, l.localCode AS localCode, l.deleted AS deleted
            FROM LocaleEntity l
            WHERE l.localCode IN :localCodes
            """)
    List<LanguageRow> findLanguageRows(@Param("localCodes") Collection<String> localCodes);

    boolean existsByLocalCodeAndEnabledTrueAndDeletedFalse(String localCode);

    @Query("""
            SELECT locale FROM LocaleEntity locale
            WHERE locale.defaultLocale = :defaultLocale AND locale.enabled = :enabled AND locale.deleted = false
            """)
    LocaleEntity findByDefaultLocaleAndEnabled(@Param("defaultLocale") Boolean defaultLocale,
                                              @Param("enabled") Boolean enabled);

    /**
     * 译文管理写入所需的语言投影，提供语言 ID、标签和软删除状态。
     */
    interface LanguageRow {
        long getId();

        String getLocalCode();

        boolean getDeleted();
    }
}
