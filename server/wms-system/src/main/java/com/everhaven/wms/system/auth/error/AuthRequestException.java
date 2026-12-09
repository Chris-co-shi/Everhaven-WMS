package com.everhaven.wms.system.auth.error;

import lombok.Getter;
import lombok.experimental.Accessors;

/**
 * 跨越认证用例与 HTTP 边界的认证拒绝，只携带错误分类。
 */
@Getter
@Accessors(fluent = true)
public final class AuthRequestException extends RuntimeException {

    private final AuthRequestErrorCode errorCode;

    public AuthRequestException(AuthRequestErrorCode errorCode) {
        super(errorCode.code());
        this.errorCode = errorCode;
    }
}
