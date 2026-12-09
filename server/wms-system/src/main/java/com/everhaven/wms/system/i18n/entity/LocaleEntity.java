package com.everhaven.wms.system.i18n.entity;

import com.everhaven.wms.common.id.SnowflakeId;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.Setter;

import java.time.OffsetDateTime;

/**
 * 映射 WMS 的语言目录表 {@code locale}。
 * 保存规范化语言编码、显示名称、启用和默认状态，以及排序、软删除与审计信息。
 * 记录版本用于发现并发修改，译文通过语言 ID 关联此记录。
 *
 * @author 史偕成
 * @date 2026/12/06 23:34
 */
@Getter
@Setter
@Entity
@Table(name = "i18n_locale")
public class LocaleEntity {
    @Id
    @SnowflakeId
    private Long id;

    @Column(name = "locale_code", nullable = false, unique = true, length = 35)
    private String localCode;

    @Column(name = "display_name", nullable = false, length = 100)
    private String displayName;

    @Column(name = "native_name", nullable = false, length = 100)
    private String nativeName;

    @Column(name = "enabled", nullable = false)
    private Boolean enabled = true;

    @Column(name = "is_default", nullable = false)
    private Boolean defaultLocale = false;

    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder = 0;

    @Version
    @Column(name = "revision", nullable = false)
    private long revision = 1;

    @Column(name = "deleted", nullable = false)
    private boolean deleted;

    @Column(name = "created_by", nullable = false, length = 128)
    private String createdBy;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_by", nullable = false, length = 128)
    private String updatedBy;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;
}
