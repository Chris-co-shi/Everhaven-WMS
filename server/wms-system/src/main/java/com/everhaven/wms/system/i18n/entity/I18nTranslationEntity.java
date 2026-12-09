package com.everhaven.wms.system.i18n.entity;

import com.everhaven.wms.common.id.SnowflakeId;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

/**
 * 映射国际化译文表 {@code i18n_translation}。
 * 通过消息 ID 和语言 ID 标识所属定义及语言，两者组合唯一。
 * 译文的并发编辑由所属消息的聚合版本协调。
 */
@Getter
@Setter
@Entity
@Table(name = "i18n_translation", uniqueConstraints = @UniqueConstraint(columnNames = {"message_id", "locale_id"}))
public class I18nTranslationEntity {
    @Id
    @SnowflakeId
    private Long id;

    @Column(name = "message_id", nullable = false)
    private Long messageId;

    @Column(name = "locale_id", nullable = false)
    private Long localeId;

    @Column(name = "message_text", nullable = false, length = 4096)
    private String messageText;
}
