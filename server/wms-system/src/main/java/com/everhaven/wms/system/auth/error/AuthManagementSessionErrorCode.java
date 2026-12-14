package com.everhaven.wms.system.auth.error;

import com.everhaven.core.error.ErrorCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;

/** 会话管理业务拒绝的稳定错误码。 */
@Getter
@Accessors(fluent = true)
@RequiredArgsConstructor
public enum AuthManagementSessionErrorCode implements ErrorCode {
    INVALID_REVOCATION("AUTH_INVALID_SESSION_REVOCATION", "system.auth.session.invalid_revocation", "会话撤销参数不合法"),
    SESSION_NOT_FOUND("AUTH_SESSION_NOT_FOUND", "system.auth.session.not_found", "该账号下未找到会话"),
    COMMAND_NOT_FOUND("AUTH_SESSION_COMMAND_NOT_FOUND", "system.auth.session.command_not_found", "未找到该会话撤销命令"),
    COMMAND_CONFLICT("AUTH_SESSION_COMMAND_CONFLICT", "system.auth.session.command_conflict", "同一撤销命令不能修改原因");

    private final String code;
    private final String messageKey;
    private final String defaultMessage;
}
