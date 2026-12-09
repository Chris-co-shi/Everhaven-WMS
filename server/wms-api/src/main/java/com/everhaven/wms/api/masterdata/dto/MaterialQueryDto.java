package com.everhaven.wms.api.masterdata.dto;

/**
 * 预留给物料查询契约的条件对象。
 *
 * @param code 查询使用的物料编码
 */
public record MaterialQueryDto(
        String code
) {
}
