package com.everhaven.wms.system.i18n.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.everhaven.wms.system.i18n.entity.LocaleEntity;

/**
 * 返回语言目录的管理视图。
 * ID 使用字符串传输，以便 JavaScript 客户端精确保留雪花 ID。
 *
 * @param id 语言记录的雪花 ID
 * @param localeCode 规范化的语言标签
 * @param displayName 管理列表中的显示名称
 * @param nativeName 语言本地名称
 * @param enabled 是否参与运行时语言选择
 * @param defaultLocale 是否为 WMS 默认语言
 * @param sortOrder 展示排序
 * @param version 当前语言记录版本
 */
public record LocaleResponse(String id, String localeCode, String displayName, String nativeName,
                             boolean enabled, boolean defaultLocale, int sortOrder, @JsonFormat(shape = JsonFormat.Shape.STRING) long version) {

    public static LocaleResponse from(LocaleEntity locale) {
        return new LocaleResponse(locale.getId().toString(), locale.getLocalCode(), locale.getDisplayName(),
                locale.getNativeName(), locale.getEnabled(), locale.getDefaultLocale(),
                locale.getSortOrder(), locale.getRevision());
    }
}
