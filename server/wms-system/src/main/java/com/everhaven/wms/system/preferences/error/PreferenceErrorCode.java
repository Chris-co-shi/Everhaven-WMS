package com.everhaven.wms.system.preferences.error;

import com.everhaven.core.error.ErrorCode;

/** 偏好字段校验与版本冲突的稳定业务错误。 */
public enum PreferenceErrorCode implements ErrorCode {
    INVALID("system.preferences.invalid", "system.preferences.invalid", "偏好值不合法"),
    STALE("DATA_VERSION_CONFLICT", "common.versionconflict", "偏好已变更，请重新读取");

    private final String code;
    private final String key;
    private final String message;

    PreferenceErrorCode(String code, String key, String message) {
        this.code = code;
        this.key = key;
        this.message = message;
    }

    @Override
    public String code() { return code; }

    @Override
    public String defaultMessage() { return message; }

    @Override
    public String messageKey() { return key; }
}
