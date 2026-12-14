package com.everhaven.wms.system.i18n.service;

import com.everhaven.i18n.validation.I18nRules;
import com.everhaven.wms.common.error.WmsException;
import com.everhaven.wms.common.error.WmsFieldException;
import com.everhaven.wms.system.auth.service.AuthSecurityAuditService;
import com.everhaven.wms.system.preferences.service.EnterpriseDefaultLanguage;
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
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import static com.everhaven.wms.system.i18n.error.SystemErrorCode.LOCALE_CODE_EXISTS;
import static com.everhaven.wms.system.i18n.error.SystemErrorCode.LOCALE_CRITICAL_MESSAGES_MISSING;
import static com.everhaven.wms.system.i18n.error.SystemErrorCode.LOCALE_DEFAULT_MUST_BE_ENABLED;
import static com.everhaven.wms.system.i18n.error.SystemErrorCode.LOCALE_DEFAULT_REQUIRED;
import static com.everhaven.wms.system.i18n.error.SystemErrorCode.LOCALE_INVALID;
import static com.everhaven.wms.system.i18n.error.SystemErrorCode.LOCALE_INVALID_DISPLAY_NAME;
import static com.everhaven.wms.system.i18n.error.SystemErrorCode.LOCALE_INVALID_EXPECTED_VERSION;
import static com.everhaven.wms.system.i18n.error.SystemErrorCode.LOCALE_INVALID_NATIVE_NAME;
import static com.everhaven.wms.system.i18n.error.SystemErrorCode.LOCALE_NOT_FOUND;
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
    private static final Set<String> CRITICAL_MESSAGES = Set.of(
            "navigation.signin", "auth.login.welcome", "auth.username", "auth.password",
            "auth.temporarypassword", "auth.newpassword", "auth.changepassword", "auth.signout", "common.cancel",
            "system.auth.account.last_administrator", "system.auth.account.incorrect_password");

    private final LocaleRepository locales;

    private final ApplicationEventPublisher events;

    private final EnterpriseDefaultLanguage defaultLanguage;
    private final AuthSecurityAuditService audit;

    public LocaleManagementService(LocaleRepository locales, ApplicationEventPublisher events,
                                   EnterpriseDefaultLanguage defaultLanguage, AuthSecurityAuditService audit) {
        this.locales = locales;
        this.events = events;
        this.defaultLanguage = defaultLanguage;
        this.audit = audit;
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
        var settings = new Settings(request.displayName(), request.nativeName(), Boolean.TRUE.equals(request.enabled()),
                Boolean.TRUE.equals(request.defaultLocale()), request.sortOrder() == null ? 0 : request.sortOrder());
        if (settings.enabled()) {
            throw new WmsException(LOCALE_CRITICAL_MESSAGES_MISSING);
        }

        var systemSettings = defaultLanguage.lockSettings();
        locales.lockForManagementWrite();
        if (Boolean.TRUE.equals(locales.existsByLocalCode(code))) {
            throw new WmsFieldException(LOCALE_CODE_EXISTS, "localeCode");
        }

        var now = OffsetDateTime.now(ZoneOffset.UTC);
        boolean makeDefault = resolveDefault(null, settings, actor, now);
        var locale = new LocaleEntity(code, settings.displayName(), settings.nativeName(), settings.enabled(),
                makeDefault, settings.sortOrder(), actor, now);
        locales.saveAndFlush(locale);
        if (makeDefault) {
            defaultLanguage.recordCatalogSelection(systemSettings, locale.getLocalCode(), actor, now);
        }
        audit.recordManagementSuccess("LOCALE_CREATED", "LOCALE", locale.getId(), actor, now,
                Map.of("locale", code, "enabled", settings.enabled(), "defaultLocale", makeDefault));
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
        var systemSettings = defaultLanguage.lockSettings();
        locales.lockForManagementWrite();
        var locale = requireLocale(id);
        requireVersion(locale, request.expectedVersion());
        if (settings.enabled() && !locale.getEnabled()
                && locales.countCriticalTranslations(id, CRITICAL_MESSAGES) != CRITICAL_MESSAGES.size()) {
            throw new WmsException(LOCALE_CRITICAL_MESSAGES_MISSING);
        }
        var now = OffsetDateTime.now(ZoneOffset.UTC);
        boolean makeDefault = resolveDefault(locale, settings, actor, now);
        locale.updateSettings(settings.displayName(), settings.nativeName(), settings.enabled(),
                makeDefault, settings.sortOrder(), actor, now);
        locales.flush();
        if (makeDefault) {
            defaultLanguage.recordCatalogSelection(systemSettings, locale.getLocalCode(), actor, now);
        }
        audit.recordManagementSuccess("LOCALE_UPDATED", "LOCALE", id, actor, now,
                Map.of("locale", locale.getLocalCode(), "enabled", settings.enabled(), "defaultLocale", makeDefault));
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
        defaultLanguage.lockSettings();
        locales.lockForManagementWrite();
        var locale = requireLocale(id);
        requireVersion(locale, expectedVersion);
        if (locale.getDefaultLocale()) {
            throw new WmsException(LOCALE_DEFAULT_REQUIRED);
        }

        var now = OffsetDateTime.now(ZoneOffset.UTC);
        locale.softDelete(actor, now);
        locales.flush();
        audit.recordManagementSuccess("LOCALE_ARCHIVED", "LOCALE", id, actor, now,
                Map.of("locale", locale.getLocalCode()));
        events.publishEvent(new LocaleCatalogChanged());
    }

    /** 表示语言目录有变更，由事务监听器在提交后处理。 */
    public record LocaleCatalogChanged() {}

    /** 目录写锁内计算新默认归属，并先释放旧默认记录占用的唯一索引。 */
    private boolean resolveDefault(LocaleEntity locale, Settings settings, String actor, OffsetDateTime now) {
        var currentDefault = locales.findByDefaultLocaleTrue().orElse(null);
        boolean makeDefault = settings.defaultLocale() || (settings.enabled() && currentDefault == null);
        if (locale != null && locale.getDefaultLocale() && !makeDefault) {
            throw new WmsException(LOCALE_DEFAULT_REQUIRED);
        }
        if (makeDefault && (currentDefault == null || locale == null
                || !Objects.equals(currentDefault.getId(), locale.getId()))) {
            defaultLanguage.requireSettingsAuthority(actor);
            if (currentDefault != null) {
                requireIncrementable(currentDefault);
                currentDefault.removeDefault(actor, now);
                locales.flush();
            }
        }
        return makeDefault;
    }

    private LocaleEntity requireLocale(long id) {
        if (id <= 0) {
            throw new WmsException(LOCALE_INVALID);
        }
        return locales.findByIdAndDeletedFalse(id).orElseThrow(() -> new WmsException(LOCALE_NOT_FOUND));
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
