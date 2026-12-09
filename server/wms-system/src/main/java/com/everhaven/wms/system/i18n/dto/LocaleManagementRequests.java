package com.everhaven.wms.system.i18n.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
/**
 * 声明语言目录管理接口的创建和更新请求。
 * 这些请求提供语言显示信息、启用状态和默认语言设置，具体约束由应用服务校验。
 */
public final class LocaleManagementRequests {
    private LocaleManagementRequests() {
    }

    /**
     * 新增语言目录记录的请求。
     * 语言编码在创建时规范化，新语言可由应用服务提升为首个默认语言。
     *
     * @param localeCode BCP 47 语言标签
     * @param displayName 管理列表显示的名称
     * @param nativeName 语言的本地名称
     * @param enabled 是否启用，省略时启用
     * @param defaultLocale 是否申请设为默认语言，省略时由首个启用语言规则决定
     * @param sortOrder 展示排序，省略时为零
     */
    public record CreateLocale(String localeCode, String displayName, String nativeName, Boolean enabled,
                               Boolean defaultLocale, Integer sortOrder) {
    }

    /**
     * 更新现有语言目录项的请求。
     * 被更新的记录由路由中的 ID 标识，语言编码沿用原记录。
     *
     * @param displayName 修改后的显示名称
     * @param nativeName 修改后的本地名称
     * @param enabled 修改后的启用状态
     * @param defaultLocale 是否将此语言设为默认
     * @param sortOrder 修改后的展示排序
     * @param expectedVersion 客户端上次读取的记录版本
     */
    public record UpdateLocale(String displayName, String nativeName, Boolean enabled, Boolean defaultLocale,
                               Integer sortOrder, @JsonFormat(shape = JsonFormat.Shape.STRING) Long expectedVersion) {
    }
}
