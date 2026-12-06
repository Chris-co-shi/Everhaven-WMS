package com.everhaven.wms.masterdata.entity;

import com.everhaven.wms.common.id.SnowflakeId;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.Setter;

/**
 * 计量单位分类。分类编码标识目录中的一项分类。
 */
@Getter
@Setter
@Entity
@Table(name = "uom_category")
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
