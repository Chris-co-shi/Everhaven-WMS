package com.everhaven.wms.common.error;

import com.everhaven.core.error.ErrorCode;

/** 将已经定位到具体输入字段的业务拒绝交给统一 HTTP 异常入口。 */
public final class WmsFieldException extends WmsException {
    private final String field;

    public WmsFieldException(ErrorCode error, String field) {
        super(error);
        this.field = field;
    }

    public String field() {
        return field;
    }
}
