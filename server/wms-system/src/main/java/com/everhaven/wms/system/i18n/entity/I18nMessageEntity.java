package com.everhaven.wms.system.i18n.entity;

import com.everhaven.wms.common.id.SnowflakeId;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.Setter;

/**
 * 映射国际化消息定义表 {@code i18n_message}。
 * 主键用于关联译文，业务调用用稳定的消息键查找定义。
 * {@code revision} 表示消息及其全部译文的聚合版本。
 */
@Getter
@Setter
@Entity
@Table(name = "i18n_message")
public class I18nMessageEntity {
    @Id
    @SnowflakeId
    private Long id;

    @Column(name = "message_key", nullable = false, unique = true, length = 160)
    private String messageKey;

    @Column(name = "context", length = 1000)
    private String context;

    @Column(name = "enable", nullable = false)
    private boolean enabled;

    @Version
    @Column(name = "revision", nullable = false)
    private long revision = 1;
}
