package com.everhaven.wms.system.i18n.repository;

import com.everhaven.wms.system.i18n.entity.I18nStandardTranslation;
import org.springframework.data.repository.Repository;

import java.util.Optional;

/** 读取特定语言的标准文本及产品占位符基准。 */
public interface I18nStandardTranslationRepository extends Repository<I18nStandardTranslation, Long> {
    Optional<I18nStandardTranslation> findByMessageKeyAndLocaleCode(String messageKey, String localeCode);
    Optional<I18nStandardTranslation> findFirstByMessageKeyOrderByLocaleCode(String messageKey);
}
