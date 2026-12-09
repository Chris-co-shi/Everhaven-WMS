package com.everhaven.wms.system.auth.dto;

/**
 * 本地登录或续登成功后的访问令牌与刷新凭据。
 *
 * @param accessToken 已签发的访问令牌
 * @param tokenType HTTP Authorization 使用的认证方式
 * @param expiresIn 令牌剩余有效期，单位为秒
 * @param refreshToken 绑定本次登录会话的一次性刷新凭据
 */
public record AuthLoginResponse(String accessToken, String tokenType, long expiresIn, String refreshToken) {

    @Override
    public String toString() {
        return "AuthLoginResponse[tokenType=" + tokenType + ", expiresIn=" + expiresIn + "]";
    }
}
