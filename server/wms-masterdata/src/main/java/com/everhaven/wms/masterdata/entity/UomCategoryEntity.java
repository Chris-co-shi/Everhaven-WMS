package com.everhaven.wms.masterdata.entity;

import com.everhaven.wms.common.id.SnowflakeId;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;
import lombok.Getter;

/**
 * 映射主数据中的计量单位分类表 {@code uom_category}。
 * 分类编码用于标识目录中的一项分类，分类名称用于展示。
 * 数据库版本字段用于检测并发修改，主键和版本由持久化引擎维护。
 */
@Getter
@Entity
@Table(name = "uom_category", uniqueConstraints = @UniqueConstraint(name = "uq_uom_category_code", columnNames = "code"))
public class UomCategoryEntity {

    @Id
    @SnowflakeId
    private Long id;

    @Column(name = "code", nullable = false)
    private String code;

    @Column(name = "name", nullable = false)
    private String name;

    @Version
    @Column(name = "revision", nullable = false)
    private Integer revision;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private UomStatus status = UomStatus.ENABLED;

    @Column(nullable = false)
    private boolean usageUnverified;

    public void changeStatus(UomStatus status) {
        this.status = status;
    }

    protected UomCategoryEntity() {
    }

    public UomCategoryEntity(String code, String name) {
        update(code, name);
    }

    public void update(String code, String name) {
        this.code = code;
        this.name = name;
    }

}
