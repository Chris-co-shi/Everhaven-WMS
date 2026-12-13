package com.everhaven.wms.system.i18n.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;

/** 由版本化交付脚本提供的标准译文，只读且独立于客户维护的译文。 */
@Entity
@Immutable
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Table(name = "i18n_standard_translation")
public class I18nStandardTranslation {
    @Id
    private Long id;

    @Column(name = "message_key")
    private String messageKey;

    @Column(name = "locale_code")
    private String localeCode;

    @Column(name = "message_text")
    private String messageText;
}
