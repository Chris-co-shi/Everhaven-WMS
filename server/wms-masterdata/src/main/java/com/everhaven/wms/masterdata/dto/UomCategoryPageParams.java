package com.everhaven.wms.masterdata.dto;

/**
 * 计量单位分类分页条件，空对象沿用按 ID 升序查询。
 *
 * @param keyword 分类编码或名称中的字面子串，忽略大小写
 * @param sortBy 允许排序的业务字段
 * @param descending 是否降序，省略时使用升序
 */
public record UomCategoryPageParams(String keyword, SortField sortBy, Boolean descending) {

    /** 分页接口允许的排序字段。 */
    public enum SortField {
        CODE, NAME, REVISION
    }
}
