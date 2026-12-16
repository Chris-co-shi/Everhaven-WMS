package com.everhaven.wms.masterdata.entity;

import com.everhaven.wms.common.id.SnowflakeId;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Getter;

/** 计量单位根，保存直接指向同维度基准的可选正整数比例。 */
@Getter
@Entity
@Table(name = "md_uom")
public class UomEntity {

    @Id
    @SnowflakeId
    private Long id;
    @Version
    private Integer revision;
    private String code;
    private String name;
    private String symbol;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id")
    private UomCategoryEntity category;
    @Column(name = "is_reference", nullable = false)
    private boolean referenceUnit;
    private short defaultScale;
    private Long refNum;
    private Long refDen;
    @Enumerated(EnumType.STRING)
    private UomStatus status = UomStatus.ENABLED;

    protected UomEntity() {
    }

    public UomEntity(UomCategoryEntity category) {
        this.category = category;
    }

    public void update(UomCategoryEntity category, String code, String name, String symbol,
                       short defaultScale, boolean referenceUnit, Long refNum, Long refDen) {
        this.category = category;
        this.code = code;
        this.name = name;
        this.symbol = symbol;
        this.defaultScale = defaultScale;
        this.referenceUnit = referenceUnit;
        this.refNum = refNum;
        this.refDen = refDen;
    }

    public void changeStatus(UomStatus status) {
        this.status = status;
    }

    public boolean eligibleForNewUse() {
        return status == UomStatus.ENABLED && category.getStatus() == UomStatus.ENABLED;
    }
}
