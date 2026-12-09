package com.everhaven.wms.masterdata.entity;

import com.everhaven.wms.common.id.SnowflakeId;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 预留计量单位目录的字段模型。
 * 描述单位编码、名称、符号、所属分类、是否为参考单位和使用状态。
 * 此类型当前处于预留阶段，计量单位实体映射尚未启用。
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
