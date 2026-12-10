package com.everhaven.wms.system.auth.dto;

import java.util.List;

/**
 * 当前会话可见的身份与有效全局授权。
 *
 * @param id 字符串形式的账号 ID
 * @param username 登录名
 * @param displayName 显示名称
 * @param enabled 账号启用状态
 * @param roles 生效的全局角色代码
 * @param permissions 生效的全局权限代码
 */
public record AuthCurrentUserView(String id, String username, String displayName, boolean enabled,
                                  List<String> roles, List<String> permissions) {
}
