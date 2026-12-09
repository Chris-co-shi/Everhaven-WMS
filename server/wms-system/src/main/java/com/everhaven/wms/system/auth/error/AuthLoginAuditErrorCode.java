package com.everhaven.wms.system.auth.error;

import com.everhaven.core.error.ErrorCode;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.experimental.Accessors;

/**
 * 登录审计用例的业务错误码。
 */
@Getter
@Accessors(fluent = true)
@RequiredArgsConstructor
public enum AuthLoginAuditErrorCode implements ErrorCode {

    INVALID_FILTER("AUTH_INVALID_LOGIN_HISTORY_FILTER", "system.auth.audit.invalid_filter", "登录历史筛选条件不合法");

    private final String code;
    private final String messageKey;
    private final String defaultMessage;
}
