package com.everhaven.wms.masterdata.dto;

import com.everhaven.wms.masterdata.entity.UomCategoryEntity;
import com.everhaven.wms.masterdata.entity.UomStatus;

/**
 * 计量单位分类的 HTTP 展示数据。
 *
 * @param id 分类 ID，以字符串传输雪花 ID
 * @param code 分类的业务编码
 * @param revision 编辑时提交的整数版本
 * @param name 分类的显示名称
 * @param status 分类自身状态
 */
public record UomCategoryResponse(String id, String code, String name, Integer revision, UomStatus status) {

    public static UomCategoryResponse from(UomCategoryEntity category) {
        return new UomCategoryResponse(
                category.getId().toString(), category.getCode(), category.getName(), category.getRevision(), category.getStatus());
    }
}
