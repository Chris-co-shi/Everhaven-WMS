package com.everhaven.wms.system.i18n.service;

import com.everhaven.core.entity.PageQuery;
import com.everhaven.core.entity.PageResult;
import com.everhaven.wms.system.i18n.dto.DirectorySearch;
import com.everhaven.wms.system.i18n.dto.I18nManagementResponses.MessageSummary;
import com.everhaven.wms.system.i18n.dto.LocaleResponse;
import com.everhaven.wms.system.i18n.repository.I18nMessageRepository;
import com.everhaven.wms.system.i18n.repository.LocaleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 在数据库中过滤、排序并分页读取管理目录。 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DirectoryPageService {
    private final LocaleRepository locales;
    private final I18nMessageRepository messages;

    public PageResult<LocaleResponse> locales(PageQuery<DirectorySearch> query) {
        var page = locales.search(keyword(query), pageable(query)).map(LocaleResponse::from);
        return result(page);
    }

    public PageResult<MessageSummary> messages(PageQuery<DirectorySearch> query) {
        var filter = query.params();
        var target = filter == null ? null : filter.targetLocale();
        var byKey = filter == null ? null : filter.messageKeySearch();
        var page = messages.search(keyword(query), target, byKey, pageable(query)).map(message -> new MessageSummary(
                message.getMessageKey(), message.getContext(), message.getEnabled(), message.getRevision(),
                message.getSourceLocale(), message.getSourceText(), message.getTargetText()));
        return result(page);
    }

    private static String keyword(PageQuery<DirectorySearch> query) {
        return query.params() == null || query.params().keyword() == null ? "" : query.params().keyword().strip();
    }

    private static PageRequest pageable(PageQuery<?> query) {
        query.validateLimits(100, Integer.MAX_VALUE);
        return PageRequest.of(Math.toIntExact(query.pageNo() - 1), Math.toIntExact(query.pageSize()));
    }

    private static <T> PageResult<T> result(Page<T> page) {
        return new PageResult<>(page.getContent(), page.getNumber() + 1L, page.getSize(),
                page.getTotalElements(), page.getTotalPages());
    }
}
