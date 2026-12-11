package com.everhaven.wms.system.i18n.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.Immutable;

/**
 * 映射国际化消息定义表 {@code i18n_message}。
 * 主键用于关联译文，业务调用用稳定的消息键查找定义。
 * 此实体只用于映射和查询，不承担写入。主键分配及聚合版本推进由管理 Store 的显式命令统一负责，
 * {@code revision} 包含消息及全部译文的变化，而非 ORM 单行乐观锁。
 */
@Getter
@Immutable
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "i18n_message")
public class I18nMessageEntity {
    @Id
    private Long id;

    @Column(name = "message_key", nullable = false, unique = true, length = 160)
    private String messageKey;

    @Column(name = "context", length = 1000)
    private String context;

    @Column(name = "enable", nullable = false)
    private boolean enabled;

    @Column(name = "revision", nullable = false)
    private long revision;
}
