package com.everhaven.wms.system.auth.error;

import com.everhaven.core.error.ErrorCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;

/**
 * 认证请求失败时使用的稳定错误码及消息键，由 HTTP 边界选择状态和语言。
 */
@Getter
@Accessors(fluent = true)
@RequiredArgsConstructor
public enum AuthRequestErrorCode implements ErrorCode {

    INVALID_CREDENTIALS("AUTH_INVALID_CREDENTIALS", "system.auth.request.invalid_credentials", "账号或密码无效"),
    LOGIN_RATE_EXCEEDED("AUTH_LOGIN_RATE_EXCEEDED", "system.auth.request.login_rate_exceeded", "认证请求过于频繁，请稍后重试"),
    INVALID_REFRESH_TOKEN("AUTH_INVALID_REFRESH_TOKEN", "system.auth.request.invalid_refresh_token", "刷新凭据或会话无效");

    private final String code;
    private final String messageKey;
    private final String defaultMessage;
}
