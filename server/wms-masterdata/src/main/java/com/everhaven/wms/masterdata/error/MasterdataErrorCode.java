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
    MD_COMMAND_CONFLICT("masterdata.uom.error.command_conflict", "请求标识已用于其他内容"),
    MD_COMMAND_NOT_FOUND("masterdata.uom.error.command_not_found", "未查到成功命令回执"),
    MD_DEPENDENCY("masterdata.uom.error.dependency", "状态或依赖阻止该操作"),
    MD_USAGE_LOCKED("masterdata.uom.error.usage_locked", "历史使用情况待核实"),
    MD_UNIT_INVALID("masterdata.uom.error.invalid", "计量单位参数不合法"),
    MD_UNIT_NOT_FOUND("masterdata.uom.error.not_found", "计量单位不存在"),
    MD_UNIT_STALE("masterdata.uom.error.stale", "单位已被修改，请核对最新值"),
    MD_UNIT_CODE_EXISTS("masterdata.uom.error.code_exists", "单位编码已存在"),
    MD_DIMENSION("masterdata.uom.error.dimension", "只允许同维度换算"),
    MD_CONVERSION_MISSING("masterdata.uom.error.conversion_missing", "缺少可用的通用换算关系"),
    MD_SCALE_EXCEEDED("masterdata.uom.error.scale_exceeded", "输入超出单位允许的小数位"),
    MD_INEXACT("masterdata.uom.error.inexact", "目标单位精度无法精确表达结果"),
    MD_QUANTITY_RANGE("masterdata.uom.error.quantity_range", "数量超出允许范围"),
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
