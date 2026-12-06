package com.everhaven.wms.masterdata.entity;

import com.everhaven.wms.common.id.SnowflakeId;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 权威计量单位目录的单表持久化实体，属于 MDM Infrastructure 数据库边界。
 *
 * <p>一个单位只属于一个类别，基准身份、Code、Symbol 与类别创建后不可普通修改；基准单位不独立启停。
 * 引用和生命周期由 Application 保证，唯一性及乐观并发由 PostgreSQL 与 BaseEntity 兜底。</p>
 */
@Getter
@Setter
@NoArgsConstructor
//@Entity
//@Table(name = "mdm_uom")
public class UomEntity {

    @Id
    @SnowflakeId
    private Long id;
    private String code;
    private String name;
    private String symbol;
    private String categoryId;
    private Boolean referenceUnit;

    private String status;
}
