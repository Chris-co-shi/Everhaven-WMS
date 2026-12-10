package com.everhaven.wms.system.i18n.service;

import com.everhaven.i18n.validation.I18nRules;
import com.everhaven.wms.common.error.WmsException;
import com.everhaven.wms.common.error.WmsFieldException;
import com.everhaven.wms.system.i18n.dto.LocaleManagementRequests.CreateLocale;
import com.everhaven.wms.system.i18n.dto.LocaleManagementRequests.UpdateLocale;
import com.everhaven.wms.system.i18n.dto.LocaleResponse;
import com.everhaven.wms.system.i18n.entity.LocaleEntity;
import com.everhaven.wms.system.i18n.error.SystemErrorCode;
import com.everhaven.wms.system.i18n.repository.LocaleRepository;
import org.springframework.stereotype.Service;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Objects;

import static com.everhaven.wms.system.i18n.error.SystemErrorCode.LOCALE_CODE_EXISTS;
import static com.everhaven.wms.system.i18n.error.SystemErrorCode.LOCALE_DEFAULT_MUST_BE_ENABLED;
import static com.everhaven.wms.system.i18n.error.SystemErrorCode.LOCALE_DEFAULT_REQUIRED;
import static com.everhaven.wms.system.i18n.error.SystemErrorCode.LOCALE_INVALID;
import static com.everhaven.wms.system.i18n.error.SystemErrorCode.LOCALE_INVALID_DISPLAY_NAME;
import static com.everhaven.wms.system.i18n.error.SystemErrorCode.LOCALE_INVALID_EXPECTED_VERSION;
import static com.everhaven.wms.system.i18n.error.SystemErrorCode.LOCALE_INVALID_NATIVE_NAME;
import static com.everhaven.wms.system.i18n.error.SystemErrorCode.LOCALE_NOT_FOUNT;
import static com.everhaven.wms.system.i18n.error.SystemErrorCode.LOCALE_STALE;
import static com.everhaven.wms.system.i18n.error.SystemErrorCode.LOCALE_VERSION_EXHAUSTED;

/**
 * 实现语言目录的创建、查看、更新及软删除。
 * 负责语言标签规范化、默认语言切换、版本校验和审计字段更新。
 * 保留软删除语言的记录和历史译文，以便现有消息聚合继续维护。
 */
@Service
@Transactional(readOnly = true)
public class LocaleManagementService {
    private final LocaleRepository locales;

    private final ApplicationEventPublisher events;

    public LocaleManagementService(LocaleRepository locales, ApplicationEventPublisher events) {
        this.locales = locales;
        this.events = events;
    }

    public List<LocaleResponse> list() {
        return locales.findAllByDeletedFalseOrderBySortOrderAscLocalCodeAsc().stream()
                .map(LocaleResponse::from)
                .toList();
    }

    public LocaleResponse get(long id) {
        return LocaleResponse.from(requireLocale(id));
    }

    /**
     * 创建语言记录并填充审计信息。
     * 语言目录首次出现启用语言时，将其设为默认语言。
     *
     * @param request 语言编码及初始设置
     * @param actor 写入创建和更新审计字段的操作人
     * @return 创建后的语言记录与当前版本
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public LocaleResponse create(CreateLocale request, String actor) {
        String code = normalizeCode(request.localeCode());
        var settings = new Settings(request.displayName(), request.nativeName(), request.enabled() == null || request.enabled(),
                Boolean.TRUE.equals(request.defaultLocale()), request.sortOrder() == null ? 0 : request.sortOrder());

        // 空语言表也要串行初始化默认语言，因此锁定整张小表的写入。
        locales.lockForManagementWrite();
        if (Boolean.TRUE.equals(locales.existsByLocalCode(code))) {
            throw new WmsFieldException(LOCALE_CODE_EXISTS, "localeCode");
        }

        var locale = new LocaleEntity();
        locale.setLocalCode(code);
        var now = OffsetDateTime.now(ZoneOffset.UTC);
        locale.setCreatedBy(actor);
        locale.setCreatedAt(now);
        applySettings(locale, settings, actor, now);
        locales.saveAndFlush(locale);
        events.publishEvent(new LocaleCatalogChanged());
        return LocaleResponse.from(locale);
    }

    /**
     * 按客户端版本更新语言设置，必要时在同一事务中切换默认语言。
     *
     * @param id 语言目录记录 ID
     * @param request 新设置以及客户端读取的版本
     * @param actor 写入更新审计字段的操作人
     * @return 更新后的语言记录与当前版本
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public LocaleResponse update(long id, UpdateLocale request, String actor) {
        if (request.enabled() == null || request.defaultLocale() == null || request.sortOrder() == null) {
            throw new WmsException(LOCALE_INVALID);
        }
        var settings = new Settings(request.displayName(), request.nativeName(), request.enabled(),
                request.defaultLocale(), request.sortOrder());
        locales.lockForManagementWrite();
        var locale = requireLocale(id);
        requireVersion(locale, request.expectedVersion());
        applySettings(locale, settings, actor, OffsetDateTime.now(ZoneOffset.UTC));
        locales.flush();
        events.publishEvent(new LocaleCatalogChanged());
        return LocaleResponse.from(locale);
    }

    /**
     * 软删除非默认语言并将其停用，保留已有译文。
     *
     * @param id 语言目录记录 ID
     * @param expectedVersion 客户端读取的记录版本
     * @param actor 写入更新审计字段的操作人
     */
    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void delete(long id, Long expectedVersion, String actor) {
        locales.lockForManagementWrite();
        var locale = requireLocale(id);
        requireVersion(locale, expectedVersion);
        if (locale.getDefaultLocale()) {
            throw new WmsException(LOCALE_DEFAULT_REQUIRED);
        }

        locale.setDeleted(true);
        locale.setEnabled(false);
        markUpdated(locale, actor, OffsetDateTime.now(ZoneOffset.UTC));
        locales.flush();
        events.publishEvent(new LocaleCatalogChanged());
    }

    /** 表示语言目录有变更，由事务监听器在提交后处理。 */
    public record LocaleCatalogChanged() {}

    private void applySettings(LocaleEntity locale, Settings settings, String actor, OffsetDateTime now) {
        var currentDefault = locales.findByDefaultLocaleTrue().orElse(null);
        boolean makeDefault = settings.defaultLocale() || (settings.enabled() && currentDefault == null);
        if (locale.getDefaultLocale() && !makeDefault) {
            throw new WmsException(LOCALE_DEFAULT_REQUIRED);
        }
        if (makeDefault && currentDefault != null && !Objects.equals(currentDefault.getId(), locale.getId())) {
            requireIncrementable(currentDefault);
            currentDefault.setDefaultLocale(false);
            markUpdated(currentDefault, actor, now);
            locales.flush();
        }
        locale.setDisplayName(settings.displayName());
        locale.setNativeName(settings.nativeName());
        locale.setEnabled(settings.enabled());
        locale.setDefaultLocale(makeDefault);
        locale.setSortOrder(settings.sortOrder());
        markUpdated(locale, actor, now);
    }

    private LocaleEntity requireLocale(long id) {
        if (id <= 0) {
            throw new WmsException(LOCALE_INVALID);
        }
        return locales.findByIdAndDeletedFalse(id).orElseThrow(() -> new WmsException(LOCALE_NOT_FOUNT));
    }

    private static String normalizeCode(String code) {
        try {
            return I18nRules.localeCode(code);
        } catch (IllegalArgumentException exception) {
            throw new WmsException(LOCALE_INVALID, LOCALE_INVALID.defaultMessage(), exception);
        }
    }

    private static void requireVersion(LocaleEntity locale, Long expectedVersion) {
        if (expectedVersion == null || expectedVersion < 0) {
            throw new WmsFieldException(LOCALE_INVALID_EXPECTED_VERSION, "expectedVersion");
        }
        if (locale.getRevision() != expectedVersion) {
            throw new WmsException(LOCALE_STALE);
        }
        requireIncrementable(locale);
    }

    private static void requireIncrementable(LocaleEntity locale) {
        if (locale.getRevision() == Long.MAX_VALUE) {
            throw new WmsException(LOCALE_VERSION_EXHAUSTED);
        }
    }

    private static void markUpdated(LocaleEntity locale, String actor, OffsetDateTime now) {
        locale.setUpdatedBy(actor);
        locale.setUpdatedAt(now);
    }

    private static String name(String field, String value, SystemErrorCode invalidName) {
        if (value == null || value.isBlank() || value.strip().length() > 100) {
            throw new WmsFieldException(invalidName, field);
        }
        return value.strip();
    }

    /**
     * 归集创建和更新共用的语言设置。
     * 在使用前校验显示名称，并确保准备设为默认的语言处于启用状态。
     */
    private record Settings(String displayName, String nativeName, boolean enabled, boolean defaultLocale, int sortOrder) {
        private Settings {
            displayName = name("displayName", displayName, LOCALE_INVALID_DISPLAY_NAME);
            nativeName = name("nativeName", nativeName, LOCALE_INVALID_NATIVE_NAME);
            if (defaultLocale && !enabled) {
                throw new WmsException(LOCALE_DEFAULT_MUST_BE_ENABLED);
            }
        }
    }
}
