package com.everhaven.wms.system.auth.dto;

/**
 * 浏览器或手持终端提交的本地账号密码登录请求。
 *
 * @param username 登录名
 * @param password 用户提交的原始密码
 */
public record AuthLoginRequest(String username, String password) {

    @Override
    public String toString() {
        return "AuthLoginRequest[credentials redacted]";
    }
}
