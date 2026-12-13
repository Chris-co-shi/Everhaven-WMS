package com.everhaven.wms.system.i18n.dto;

/**
 * 语言和消息管理列表共用的过滤条件。
 * @param keyword 不区分大小写的字面子串，空值表示全部
 * @param targetLocale 消息列表中显示的目标语言，可空
 * @param messageKeySearch 是否按技术键搜索，空值沿用原目录搜索行为
 */
public record DirectorySearch(String keyword, String targetLocale, Boolean messageKeySearch) {
}
