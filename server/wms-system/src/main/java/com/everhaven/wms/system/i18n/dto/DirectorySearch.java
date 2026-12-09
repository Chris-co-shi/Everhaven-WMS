package com.everhaven.wms.system.i18n.dto;

/**
 * 语言和消息管理列表共用的过滤条件。
 * @param keyword 不区分大小写的字面子串，空值表示全部
 */
public record DirectorySearch(String keyword) {
}
