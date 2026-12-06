package com.everhaven.wms.masterdata.dto;

import com.everhaven.wms.masterdata.entity.UomCategoryEntity;

public record UomCategoryResponse(String id, String code, String name) {

    public static UomCategoryResponse from(UomCategoryEntity category) {
        return new UomCategoryResponse(
                category.getId().toString(), category.getCode(), category.getName());
    }
}
