package com.everhaven.wms.system.auth.dto;

/**
 * 管理员查询账号列表的过滤条件。
 *
 * @param username 登录名关键字，可为空
 * @param enabled 账号启停状态，可为空
 * @param keyword 账号、显示名称或工号关键字，可为空
 * @param mustChangePassword 首次改密状态，可为空
 */
public record AuthAccountPageParams(String username, Boolean enabled, String keyword, Boolean mustChangePassword) {
}
