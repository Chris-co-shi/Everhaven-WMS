package com.everhaven.wms.system.i18n.entity;

import com.everhaven.wms.common.id.SnowflakeId;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.util.Objects;

/**
 * 映射国际化译文表 {@code i18n_translation}。
 * 通过消息 ID 和语言 ID 标识所属定义及语言，两者组合唯一。
 * 新增通过构造方法和 JPA 主键生成完成；已保存译文的更新、删除由管理 Store 在聚合 CAS 成功后协调。
 */
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "i18n_translation", uniqueConstraints = @UniqueConstraint(columnNames = {"message_id", "locale_id"}))
public class I18nTranslationEntity {
    @Id
    @SnowflakeId
    private Long id;

    @Column(name = "message_id", nullable = false, updatable = false)
    private Long messageId;

    @Column(name = "locale_id", nullable = false, updatable = false)
    private Long localeId;

    @Column(name = "message_text", nullable = false, length = 4096)
    private String messageText;

    public I18nTranslationEntity(Long messageId, Long localeId, String messageText) {
        this.messageId = Objects.requireNonNull(messageId);
        this.localeId = Objects.requireNonNull(localeId);
        this.messageText = Objects.requireNonNull(messageText);
    }
}
