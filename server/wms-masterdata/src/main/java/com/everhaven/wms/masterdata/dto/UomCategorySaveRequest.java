package com.everhaven.wms.masterdata.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
/**
 * 计量单位分类的创建或编辑请求。
 *
 * @param id 分类 ID，创建时为空
 * @param code 分类的业务编码
 * @param name 分类的显示名称
 * @param revision 编辑时用于并发校验的记录版本
 */
public record UomCategorySaveRequest(@JsonFormat(shape = JsonFormat.Shape.STRING) Long id, String code, String name, Integer revision) {
}
