package com.everhaven.wms.system.auth.error;

import com.everhaven.core.error.ErrorCode;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;
import lombok.Getter;

/**
 * 账号维护用例的稳定业务错误码和默认文案。
 */
@Getter
@Accessors(fluent = true)
@RequiredArgsConstructor
public enum AuthAccountErrorCode implements ErrorCode {

    LAST_ADMINISTRATOR("AUTH_LAST_ADMINISTRATOR", "system.auth.account.last_administrator",
            "此操作会使系统失去最后一个有效管理入口"),
    ACCOUNT_NOT_FOUND("AUTH_ACCOUNT_NOT_FOUND", "system.auth.account.not_found", "账号不存在"),
    PROFILE_VERSION_CONFLICT("DATA_VERSION_CONFLICT", "common.versionconflict", "账号资料已更新，请重新读取"),
    INCORRECT_CURRENT_PASSWORD("AUTH_INCORRECT_CURRENT_PASSWORD", "system.auth.account.incorrect_password",
            "当前密码不正确"),
    INVALID_ACCOUNT_INPUT("AUTH_INVALID_ACCOUNT_INPUT", "system.auth.account.invalid_input", "账号维护参数不合法"),
    INVALID_PASSWORD_LENGTH("AUTH_INVALID_PASSWORD_LENGTH", "system.auth.account.invalid_password_length",
            "密码长度须为 15 至 128 个字符");

    private final String code;
    private final String messageKey;
    private final String defaultMessage;
}
