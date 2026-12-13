package com.everhaven.wms.system.i18n.entity;

import com.everhaven.wms.common.id.SnowflakeId;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.AccessLevel;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;

/**
 * 映射 WMS 的语言目录表 {@code i18n_locale}。
 * 保存规范化语言编码、显示名称、启用和默认状态，以及排序、软删除与审计信息。
 * 记录版本用于发现并发修改，译文通过语言 ID 关联此记录。
 *
 * @author 史偕成
 * @date 2026/12/06 23:34
 */
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "i18n_locale")
public class LocaleEntity {
    @Id
    @SnowflakeId
    private Long id;

    @Column(name = "locale_code", nullable = false, unique = true, length = 35, updatable = false)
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

    @Column(name = "created_by", nullable = false, length = 128, updatable = false)
    private String createdBy;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @Column(name = "updated_by", nullable = false, length = 128)
    private String updatedBy;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    /** 创建完整语言记录，默认语言归属已由应用服务在目录写锁内确定。 */
    public LocaleEntity(String localCode, String displayName, String nativeName, boolean enabled,
                        boolean defaultLocale, int sortOrder, String actor, OffsetDateTime now) {
        this.localCode = localCode;
        this.createdBy = actor;
        this.createdAt = now;
        updateSettings(displayName, nativeName, enabled, defaultLocale, sortOrder, actor, now);
    }

    /** 更新已校验的配置；主键、编码、创建信息和版本不由调用方修改。 */
    public void updateSettings(String displayName, String nativeName, boolean enabled,
                               boolean defaultLocale, int sortOrder, String actor, OffsetDateTime now) {
        this.displayName = displayName;
        this.nativeName = nativeName;
        this.enabled = enabled;
        this.defaultLocale = defaultLocale;
        this.sortOrder = sortOrder;
        markUpdated(actor, now);
    }

    /** 由目录服务切换默认语言时调用，旧默认记录须先 flush 释放唯一索引。 */
    public void removeDefault(String actor, OffsetDateTime now) {
        this.defaultLocale = false;
        markUpdated(actor, now);
    }

    /** 企业语言已校验为启用状态，目录默认标识由同一事务更新。 */
    public void selectAsDefault(String actor, OffsetDateTime now) {
        defaultLocale = true;
        markUpdated(actor, now);
    }

    /** 软删除非默认语言，保留身份及历史译文。 */
    public void softDelete(String actor, OffsetDateTime now) {
        this.deleted = true;
        this.enabled = false;
        markUpdated(actor, now);
    }

    private void markUpdated(String actor, OffsetDateTime now) {
        this.updatedBy = actor;
        this.updatedAt = now;
    }
}
