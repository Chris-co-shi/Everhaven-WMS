package com.everhaven.wms.common.error;

import com.everhaven.core.error.ErrorCode;

/**
 * 携带 WMS 业务错误码和可选诊断信息的异常。
 * 应用层用该类型报告预期的业务拒绝，HTTP 层负责呈现错误码与文案。
 *
 * @author 史偕成
 * @date 2026/12/06 01:01
 */
public class WmsException extends RuntimeException{

    private final ErrorCode errorCode;

    /**
     * @param errorCode WMS 错误分类
     */
    public WmsException(ErrorCode errorCode) {
        this(errorCode, errorCode.defaultMessage(), null);
    }

    /**
     * @param errorCode WMS 错误分类
     * @param detail 供日志诊断的补充详情
     */
    public WmsException(ErrorCode errorCode, String detail) {
        this(errorCode, detail, null);
    }

    /**
     * @param errorCode WMS 错误分类
     * @param detail 补充详情
     * @param cause 原始异常
     */
    public WmsException(ErrorCode errorCode, String detail, Throwable cause) {
        super(detail, cause);
        this.errorCode = errorCode;
    }

    /**
     * @return 稳定 WMS 错误分类
     */
    public ErrorCode errorCode() {
        return errorCode;
    }
}
