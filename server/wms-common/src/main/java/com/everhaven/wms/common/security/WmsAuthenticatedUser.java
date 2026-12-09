package com.everhaven.wms.common.security;

/**
 * 当前调用中由 WMS 认证得到的用户和会话标识。
 *
 * @param userId WMS 用户 ID
 * @param sessionId 当前登录会话 ID
 */
public record WmsAuthenticatedUser(long userId, long sessionId) {
}
