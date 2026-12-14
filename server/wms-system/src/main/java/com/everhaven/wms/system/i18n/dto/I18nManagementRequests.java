package com.everhaven.wms.system.i18n.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.everhaven.i18n.validation.I18nRules;

/**
 * 声明国际化消息管理接口的 JSON 请求结构。
 * 请求进入应用服务前，使用 Framework 规则规范化消息键并校验译文及聚合版本。
 */
public final class I18nManagementRequests {
    private I18nManagementRequests() {
    }

    /**
     * 创建国际化消息定义的请求。
     * 消息定义可以先创建，再由译文编辑接口补齐各语言文案。
     *
     * @param messageKey 稳定消息键，进入应用服务前规范化
     * @param context 给译者看的使用场景，可空
     * @param enabled 是否启用，省略时启用
     */
    public record CreateMessage(String messageKey, String context, Boolean enabled) {
        public CreateMessage {
            messageKey = I18nRules.messageKey(messageKey);
            context = I18nRules.context(context);
            enabled = enabled == null || enabled;
        }
    }

    /**
     * 修改消息说明和启用状态的请求。
     * 保存时用预期版本检查编辑期间是否有人变更过消息聚合。
     *
     * @param context 修改后的翻译场景说明，可空
     * @param enabled 消息的目标启用状态
     * @param expectedVersion 读取详情时取得的聚合版本
     */
    public record UpdateMessage(String context, Boolean enabled, @JsonFormat(shape = JsonFormat.Shape.STRING) Long expectedVersion) {
        public UpdateMessage {
            java.util.Objects.requireNonNull(enabled, "enabled");
            context = I18nRules.context(context);
            expectedVersion = I18nRules.version(expectedVersion);
        }
    }

    /**
     * 创建或更新一条语言译文的请求。
     * 保存译文参与消息聚合的并发控制，译文模板保留原始空白和位置占位符。
     *
     * @param messageText 目标语言的译文模板
     * @param expectedVersion 读取详情时取得的聚合版本
     */
    public record SaveTranslation(String messageText, @JsonFormat(shape = JsonFormat.Shape.STRING) Long expectedVersion) {
        public SaveTranslation {
            I18nRules.placeholders(messageText);
            expectedVersion = I18nRules.version(expectedVersion);
        }
    }

    /** @param expectedVersion 恢复标准译文时用于检查聚合是否已变化 */
    public record RestoreTranslation(@JsonFormat(shape = JsonFormat.Shape.STRING) Long expectedVersion) {
        public RestoreTranslation {
            expectedVersion = I18nRules.version(expectedVersion);
        }
    }

    /**
     * 按当前语言和完整译文查询其他消息键的请求。
     *
     * @param messageText 用于精确比较的译文模板
     */
    public record FindDuplicates(String messageText) {
        public FindDuplicates {
            I18nRules.placeholders(messageText);
        }
    }
}
