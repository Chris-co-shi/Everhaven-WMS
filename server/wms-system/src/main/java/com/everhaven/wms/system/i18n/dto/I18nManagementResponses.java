package com.everhaven.wms.system.i18n.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.everhaven.i18n.model.I18nMessage;
import com.everhaven.i18n.model.I18nMessageAggregate;
import com.everhaven.i18n.model.Versioned;

import java.util.List;

/**
 * 定义国际化管理接口返回给客户端的消息表示。
 * 将 Framework 的版本化聚合转换为稳定的列表和详情格式，供客户端展示和提交后续编辑。
 */
public final class I18nManagementResponses {
    private I18nManagementResponses() {
    }

    /**
     * 用于管理列表的消息定义摘要。
     *
     * @param messageKey 稳定消息键
     * @param context 翻译场景说明，可空
     * @param enabled 消息是否参与运行时解析
     * @param version 当前消息聚合版本
     * @param sourceLocale 分页查询使用的企业默认语言
     * @param sourceText 企业默认语言的实际文案，可空
     * @param targetText 所选目标语言的实际译文，可空
     */
    public record MessageSummary(String messageKey, String context, boolean enabled,
                                 @JsonFormat(shape = JsonFormat.Shape.STRING) long version,
                                 String sourceLocale, String sourceText, String targetText) {
        public static MessageSummary from(Versioned<I18nMessage> saved) {
            var message = saved.value();
            return new MessageSummary(message.messageKey(), message.context(), message.enabled(), saved.version(), null, null, null);
        }
    }

    /**
     * 用于管理详情和编辑结果的完整消息快照。
     *
     * @param messageKey 稳定消息键
     * @param context 翻译场景说明，可空
     * @param enabled 消息是否参与运行时解析
     * @param version 本次读取或保存返回的消息聚合版本
     * @param translations 整个消息下的译文列表
     */
    public record MessageDetail(String messageKey, String context, boolean enabled, @JsonFormat(shape = JsonFormat.Shape.STRING) long version,
                                List<Translation> translations) {
        public static MessageDetail from(Versioned<I18nMessageAggregate> saved) {
            var message = saved.value().message();
            var translations = saved.value().translations().stream()
                    .map(item -> new Translation(item.localeCode(), item.messageText()))
                    .toList();
            return new MessageDetail(message.messageKey(), message.context(), message.enabled(),
                    saved.version(), translations);
        }
    }

    /**
     * 消息详情中一种语言对应的译文。
     *
     * @param localeCode 规范化的语言标签
     * @param messageText 附带位置占位符的原始译文模板
     */
    public record Translation(String localeCode, String messageText) {
    }
}
