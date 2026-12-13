package com.everhaven.wms.system.i18n.error;

import com.everhaven.core.error.ErrorCode;

/**
 * 定义系统模块的稳定业务错误码及展示元数据。
 * 语言管理等用例通过错误码报告失败，消息键用于查找译文，默认文案用于译文不可用时展示。
 * HTTP 边界通过 {@code Result.code} 传递该业务码。
 *
 * @author 史偕成
 * @date 2026/12/07 09:52
 */
public enum SystemErrorCode implements ErrorCode {

    STANDARD_TRANSLATION_MISSING("I18N_STANDARD_TRANSLATION_MISSING", "system.messages.standard_missing",
            "没有可恢复的版本化标准译文"),
    STANDARD_TRANSLATION_PLACEHOLDERS("I18N_STANDARD_TRANSLATION_PLACEHOLDERS", "system.messages.standard_placeholders",
            "译文占位符必须与产品标准文案一致"),
    LOCALE_CRITICAL_MESSAGES_MISSING("LOCALE_CRITICAL_MESSAGES_MISSING", "system.locales.critical_messages_missing",
            "请先补齐登录、改密和关键安全文案，再启用语言"),
    LOCALE_NOT_FOUND("LOCALE_NOT_FOUNT", "system.locale.error.not_found", "语言不存在"),
    LOCALE_INVALID("LOCALE_INVALID", "system.locale.error.invalid", "语言参数不合法"),
    LOCALE_INVALID_EXPECTED_VERSION("LOCALE_INVALID", "system.locale.error.invalid_expected_version",
            "必须提供非负的 expectedVersion"),
    LOCALE_INVALID_DISPLAY_NAME("LOCALE_INVALID", "system.locale.error.invalid_display_name",
            "显示名称须为 1 至 100 个字符"),
    LOCALE_INVALID_NATIVE_NAME("LOCALE_INVALID", "system.locale.error.invalid_native_name",
            "本地名称须为 1 至 100 个字符"),
    LOCALE_CODE_EXISTS("LOCALE_CODE_EXISTS", "system.locale.error.code_exists", "语言编码已存在"),
    LOCALE_STALE("LOCALE_STALE", "system.locale.error.stale", "语言已被修改，请刷新后重试"),
    LOCALE_DEFAULT_REQUIRED("LOCALE_DEFAULT_REQUIRED", "system.locale.error.default_required", "请先切换默认语言"),
    LOCALE_DEFAULT_MUST_BE_ENABLED("LOCALE_DEFAULT_MUST_BE_ENABLED",
            "system.locale.error.default_must_be_enabled", "默认语言必须启用"),
    LOCALE_VERSION_EXHAUSTED("LOCALE_VERSION_EXHAUSTED",
            "system.locale.error.version_exhausted", "语言版本已耗尽，无法继续修改");

    private final String code;
    private final String messageKey;
    private final String defaultMessage;

    SystemErrorCode(String code, String messageKey, String defaultMessage) {
        this.code = code;
        this.messageKey = messageKey;
        this.defaultMessage = defaultMessage;
    }

    @Override
    public String code() {
        return code;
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
