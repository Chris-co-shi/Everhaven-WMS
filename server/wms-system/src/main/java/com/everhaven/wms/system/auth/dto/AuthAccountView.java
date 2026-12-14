package com.everhaven.wms.system.auth.dto;

import java.time.OffsetDateTime;
import java.util.List;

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
 * @param employeeNumber 选填工号
 * @param email 选填联系邮箱
 * @param note 管理员可见备注
 * @param version 资料与账号状态版本，以字符串传输
 * @param mustChangePassword 该账号的凭据是否须先完成改密
 * @param roleNames 用户分页及详情返回的已授予且启用的全局角色名称
 * @param lastSuccessfulLogin 用户分页及详情返回的最近一次成功登录时间
 */
public record AuthAccountView(
        String id, String username, String displayName, boolean enabled,
        OffsetDateTime createdAt, String createdBy, OffsetDateTime updatedAt, String updatedBy,
        String employeeNumber, String email, String note, String version, boolean mustChangePassword,
        List<String> roleNames, OffsetDateTime lastSuccessfulLogin) {
}
