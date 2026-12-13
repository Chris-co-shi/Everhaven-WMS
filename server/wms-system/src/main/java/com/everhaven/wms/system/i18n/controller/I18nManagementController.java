package com.everhaven.wms.system.i18n.controller;

import com.everhaven.core.entity.PageQuery;
import com.everhaven.core.entity.PageResult;
import com.everhaven.core.entity.Result;
import com.everhaven.core.security.CurrentUserProvider;
import com.everhaven.wms.common.security.WmsAuthenticatedUser;
import com.everhaven.wms.system.i18n.service.I18nManagementWrites;
import com.everhaven.wms.system.i18n.dto.DirectorySearch;
import com.everhaven.wms.system.i18n.service.DirectoryPageService;
import com.everhaven.i18n.management.I18nManagementService;
import com.everhaven.i18n.validation.I18nRules;
import com.everhaven.wms.system.i18n.dto.I18nManagementRequests.CreateMessage;
import com.everhaven.wms.system.i18n.dto.I18nManagementRequests.FindDuplicates;
import com.everhaven.wms.system.i18n.dto.I18nManagementRequests.SaveTranslation;
import com.everhaven.wms.system.i18n.dto.I18nManagementRequests.RestoreTranslation;
import com.everhaven.wms.system.i18n.dto.I18nManagementRequests.UpdateMessage;
import com.everhaven.wms.system.i18n.dto.I18nManagementResponses.MessageDetail;
import com.everhaven.wms.system.i18n.dto.I18nManagementResponses.MessageSummary;
import com.everhaven.wms.system.i18n.error.InvalidPathException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Comparator;
import java.util.List;
import java.util.function.UnaryOperator;

/**
 * 提供 WMS 国际化消息的 HTTP 管理接口。
 * 负责接收消息键、语言标签和编辑版本，并将 Framework 返回的消息摘要、聚合和查重结果转换成响应 DTO。
 * 消息与译文的保存规则由 {@link I18nManagementService} 执行。
 */
@RestController
@RequestMapping(I18nManagementController.PATH)
public class I18nManagementController {
    static final String PATH = "/i18n/messages";

    private final I18nManagementService service;

    private final I18nManagementWrites writes;
    private final CurrentUserProvider<WmsAuthenticatedUser> current;

    public I18nManagementController(I18nManagementService service, DirectoryPageService pages,
                                     I18nManagementWrites writes, CurrentUserProvider<WmsAuthenticatedUser> current) {
        this.service = service;
        this.pages = pages;
        this.writes = writes;
        this.current = current;
    }

    private final DirectoryPageService pages;

    @PostMapping("/page")
    public Result<PageResult<MessageSummary>> page(@RequestBody PageQuery<DirectorySearch> query) {
        return Result.success(pages.messages(query));
    }

    @GetMapping
    public Result<List<MessageSummary>> list() {
        return Result.success(service.messages().stream()
                .map(MessageSummary::from)
                .sorted(Comparator.comparing(MessageSummary::messageKey))
                .toList());
    }

    @GetMapping("/{messageKey}")
    public Result<MessageDetail> get(@PathVariable("messageKey") String messageKey) {
        String key = validatePath(messageKey, I18nRules::messageKey);
        return Result.success(MessageDetail.from(service.message(key)));
    }

    @PostMapping
    public Result<MessageDetail> create(@RequestBody CreateMessage request) {
        return Result.success(writes.create(request, current.require().userId()));
    }

    /**
     * 使用请求中的聚合版本保存消息说明和启用状态。
     */
    @PutMapping("/{messageKey}")
    public Result<MessageDetail> update(@PathVariable("messageKey") String messageKey,
                                        @RequestBody UpdateMessage request) {
        String key = validatePath(messageKey, I18nRules::messageKey);
        return Result.success(writes.update(key, request, current.require().userId()));
    }

    /**
     * 更新路径中指定语言的译文，并返回该消息的最新聚合版本。
     */
    @PutMapping("/{messageKey}/translations/{localeCode}")
    public Result<MessageDetail> saveTranslation(@PathVariable("messageKey") String messageKey,
                                                  @PathVariable("localeCode") String localeCode,
                                                  @RequestBody SaveTranslation request) {
        String key = validatePath(messageKey, I18nRules::messageKey);
        String language = validatePath(localeCode, I18nRules::localeCode);
        return Result.success(writes.saveTranslation(key, language, request.messageText(),
                request.expectedVersion(), current.require().userId()));
    }

    @PostMapping("/{messageKey}/translations/{localeCode}/restore-standard")
    public Result<MessageDetail> restoreStandardTranslation(@PathVariable("messageKey") String messageKey,
            @PathVariable("localeCode") String localeCode, @RequestBody RestoreTranslation request) {
        String key = validatePath(messageKey, I18nRules::messageKey);
        String language = validatePath(localeCode, I18nRules::localeCode);
        return Result.success(writes.restoreTranslation(key, language, request.expectedVersion(), current.require().userId()));
    }

    /**
     * 查询同语言下使用相同译文的其他消息键，供编辑界面提示。
     */
    @PostMapping("/{messageKey}/translations/{localeCode}/duplicates")
    public Result<List<String>> findDuplicates(@PathVariable("messageKey") String messageKey,
                                               @PathVariable("localeCode") String localeCode,
                                               @RequestBody FindDuplicates request) {
        String key = validatePath(messageKey, I18nRules::messageKey);
        String language = validatePath(localeCode, I18nRules::localeCode);
        return Result.success(service.duplicateMessageKeys(key, language, request.messageText()));
    }


    private static String validatePath(String value, UnaryOperator<String> rule) {
        try {
            return rule.apply(value);
        } catch (IllegalArgumentException exception) {
            throw new InvalidPathException(exception);
        }
    }
}
