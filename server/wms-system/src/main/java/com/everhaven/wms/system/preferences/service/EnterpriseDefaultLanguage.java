package com.everhaven.wms.system.preferences.service;

import com.everhaven.wms.common.error.WmsException;
import com.everhaven.wms.system.auth.repository.AuthGlobalPermissionRepository;
import com.everhaven.wms.system.auth.service.AuthSecurityAuditService;
import com.everhaven.wms.system.i18n.repository.LocaleRepository;
import com.everhaven.wms.system.i18n.service.LocaleManagementService.LocaleCatalogChanged;
import com.everhaven.wms.system.preferences.entity.PreferenceEntity;
import com.everhaven.wms.system.preferences.repository.PreferenceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.Objects;

import static com.everhaven.wms.system.i18n.error.SystemErrorCode.LOCALE_DEFAULT_MUST_BE_ENABLED;

/** 在系统设置行锁之后协调目录默认投影，保持两处变更与审计同事务提交。 */
@Component
@RequiredArgsConstructor
@Transactional(propagation = Propagation.MANDATORY)
public class EnterpriseDefaultLanguage {
    private final PreferenceRepository preferences;
    private final LocaleRepository locales;
    private final AuthGlobalPermissionRepository permissions;
    private final AuthSecurityAuditService audit;
    private final ApplicationEventPublisher events;

    public PreferenceEntity lockSettings() {
        return preferences.lockSystemDefaults().orElseThrow();
    }

    public void switchCatalog(String code, String actor, OffsetDateTime now) {
        locales.lockForManagementWrite();
        var next = locales.findByLocalCodeAndEnabledTrueAndDeletedFalse(code)
                .orElseThrow(() -> new WmsException(LOCALE_DEFAULT_MUST_BE_ENABLED));
        var previous = locales.findByDefaultLocaleTrue().orElseThrow();
        if (!Objects.equals(previous.getId(), next.getId())) {
            previous.removeDefault(actor, now);
            locales.flush();
            next.selectAsDefault(actor, now);
            locales.flush();
            events.publishEvent(new LocaleCatalogChanged());
        }
    }

    public void requireSettingsAuthority(String actor) {
        long id;
        try {
            id = Long.parseLong(actor);
        } catch (NumberFormatException invalidActor) {
            throw new AccessDeniedException("切换企业默认语言需要系统默认设置权限");
        }
        if (!permissions.hasPermission(id, "system:preferences:manage")) {
            throw new AccessDeniedException("切换企业默认语言需要系统默认设置权限");
        }
    }

    /** 旧目录接口已确认授权并更新目录投影后，同事务同步企业默认值。 */
    public void recordCatalogSelection(PreferenceEntity settings, String code, String actor, OffsetDateTime now) {
        String previous = settings.values().locale();
        if (!Objects.equals(previous, code)) {
            settings.changeDefaultLanguage(code);
            preferences.flush();
            audit.recordManagementSuccess("ENTERPRISE_DEFAULT_LANGUAGE_CHANGED", "SYSTEM_PREFERENCE", settings.getId(),
                    actor, now, Map.of("previousLocale", previous, "locale", code));
        }
    }
}
