package com.everhaven.wms.system.auth.dto;

import java.time.OffsetDateTime;

/**
 * 账号维护用例返回的账号资料与审计信息。
 *
 * @param id 账号 ID，以字符串传输雪花 ID
 * @param username 规范化后的登录名
 * @param displayName 账号显示名称
 * @param enabled 账号是否启用
 * @param createdAt 创建时间
 * @param createdBy 创建操作者
 * @param updatedAt 最近修改时间
 * @param updatedBy 最近修改操作者
 */
public record AuthAccountView(
        String id, String username, String displayName, boolean enabled,
        OffsetDateTime createdAt, String createdBy, OffsetDateTime updatedAt, String updatedBy) {
}
