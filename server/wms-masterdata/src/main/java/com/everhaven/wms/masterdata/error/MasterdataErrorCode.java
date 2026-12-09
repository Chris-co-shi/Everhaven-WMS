package com.everhaven.wms.masterdata.error;

import com.everhaven.core.error.ErrorCode;

/**
 * 定义主数据模块用例的稳定业务错误码。
 * 计量单位分类用例用这些错误码报告参数、记录不存在、编码冲突和请求版本过期。
 * 统一异常入口根据消息键查找译文，并通过响应体中的业务码标识原因。
 */
public enum MasterdataErrorCode implements ErrorCode {
    UOM_CATEGORY_INVALID("masterdata.uom_category.error.invalid", "计量单位分类参数不合法"),
    UOM_CATEGORY_NOT_FOUND("masterdata.uom_category.error.not_found", "计量单位分类不存在"),
    UOM_CATEGORY_CODE_EXISTS("masterdata.uom_category.error.code_exists", "分类编码已存在"),
    UOM_CATEGORY_STALE("masterdata.uom_category.error.stale", "分类已被修改或删除，请刷新后重试");

    private final String messageKey;
    private final String defaultMessage;

    MasterdataErrorCode(String messageKey, String defaultMessage) {
        this.messageKey = messageKey;
        this.defaultMessage = defaultMessage;
    }

    @Override
    public String code() {
        return name();
    }

    @Override
    public String messageKey() {
        return messageKey;
    }

    @Override
    public String defaultMessage() {
        return defaultMessage;
    }
}
