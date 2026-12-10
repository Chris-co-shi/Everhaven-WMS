package com.everhaven.wms.system.auth.dto;

/**
 * Web 登录或续登时返回的短期访问令牌。
 *
 * @param accessToken 已签发的访问令牌
 * @param tokenType HTTP Authorization 使用的认证方式
 * @param expiresIn 令牌剩余有效期，单位为秒
 */
public record AuthLoginResponse(String accessToken, String tokenType, long expiresIn) {

    @Override
    public String toString() {
        return "AuthLoginResponse[tokenType=" + tokenType + ", expiresIn=" + expiresIn + "]";
    }
}
