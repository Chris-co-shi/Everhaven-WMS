package com.everhaven.wms.system.preferences.entity;

import com.everhaven.wms.common.id.SnowflakeId;
import com.everhaven.wms.system.preferences.model.PreferenceValues;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;
import java.time.OffsetDateTime;

/** 系统默认配置或一个账号的个人覆盖项，空字段表示继承。 */
@Entity
@Table(name = "system_preference")
@EntityListeners(AuditingEntityListener.class)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Getter
public class PreferenceEntity {
    @Id
    @SnowflakeId
    private Long id;

    @Column(name = "user_id", updatable = false)
    private Long userId;

    @Version
    private Long version;

    @Column(name = "locale", length = 35)
    private String locale;

    @Column(name = "time_zone", length = 80)
    private String timeZone;

    @Column(name = "date_format", length = 16)
    private String dateFormat;

    @Column(name = "time_format", length = 16)
    private String timeFormat;

    @Column(name = "number_format", length = 16)
    private String numberFormat;

    @Column(name = "theme", length = 16)
    private String theme;

    @Column(name = "density", length = 16)
    private String density;

    @Column(name = "default_page_size")
    private Integer defaultPageSize;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    @CreatedBy
    @Column(name = "created_by", nullable = false, updatable = false, length = 128)
    private String createdBy;

    @LastModifiedBy
    @Column(name = "updated_by", nullable = false, length = 128)
    private String updatedBy;

    public PreferenceEntity(long userId) {
        this.userId = userId;
    }

    public PreferenceValues values() {
        return new PreferenceValues(locale, timeZone, dateFormat, timeFormat, numberFormat, theme, density, defaultPageSize);
    }

    /** 由语言目录旧写入口同步企业默认语言，不改其他系统设置。 */
    public void changeDefaultLanguage(String locale) {
        this.locale = locale;
    }

    public void update(PreferenceValues values) {
        locale = values.locale();
        timeZone = values.timeZone();
        dateFormat = values.dateFormat();
        timeFormat = values.timeFormat();
        numberFormat = values.numberFormat();
        theme = values.theme();
        density = values.density();
        defaultPageSize = values.defaultPageSize();
    }
}
