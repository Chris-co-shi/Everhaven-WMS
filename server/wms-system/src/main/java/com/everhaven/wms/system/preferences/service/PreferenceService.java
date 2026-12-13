package com.everhaven.wms.system.preferences.service;

import com.everhaven.i18n.runtime.I18nLocalePolicy;
import com.everhaven.wms.common.error.WmsException;
import com.everhaven.wms.common.error.WmsFieldException;
import com.everhaven.wms.system.auth.service.AuthSecurityAuditService;
import com.everhaven.wms.system.i18n.service.I18nRuntimeResources;
import com.everhaven.wms.system.preferences.dto.PreferenceModels.Change;
import com.everhaven.wms.system.preferences.dto.PreferenceModels.Field;
import com.everhaven.wms.system.preferences.dto.PreferenceModels.Options;
import com.everhaven.wms.system.preferences.dto.PreferenceModels.Reset;
import com.everhaven.wms.system.preferences.dto.PreferenceModels.Startup;
import com.everhaven.wms.system.preferences.dto.PreferenceModels.Values;
import com.everhaven.wms.system.preferences.dto.PreferenceModels.View;
import com.everhaven.wms.system.preferences.model.PreferenceValues;
import com.everhaven.wms.system.preferences.entity.PreferenceEntity;
import com.everhaven.wms.system.preferences.repository.PreferenceRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import static com.everhaven.wms.system.preferences.error.PreferenceErrorCode.INVALID;
import static com.everhaven.wms.system.preferences.error.PreferenceErrorCode.STALE;

/** 校验持久化偏好并计算系统默认值与个人覆盖后的配置。 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
public class PreferenceService {
    private static final Values EMPTY = new Values(null, null, null, null, null, null, null, null);
    private static final List<String> ZONES = ZoneId.getAvailableZoneIds().stream().sorted().toList();
    private static final List<String> DATES = List.of("short", "medium", "long");
    private static final List<String> TIMES = List.of("locale", "h12", "h23");
    private static final List<String> NUMBERS = List.of("locale", "ungrouped");
    private static final List<String> THEMES = List.of("system", "light", "dark");
    private static final List<String> DENSITIES = List.of("comfortable", "compact");
    private static final List<Integer> SIZES = List.of(10, 20, 50, 100);

    private final PreferenceRepository preferences;
    private final I18nLocalePolicy locales;
    private final I18nRuntimeResources resources;
    private final EnterpriseDefaultLanguage defaultLanguage;
    private final AuthSecurityAuditService audit;

    public View defaults() {
        var row = systemRow();
        return view(row, baseline());
    }

    public View personal(long userId) {
        return view(preferences.findByUserId(userId).orElse(null), defaults().effective());
    }

    public Startup startup() {
        var effective = defaults().effective();
        return new Startup(effective.locale(), effective.theme());
    }

    public Options options() {
        return new Options(resources.languages().stream().map(I18nRuntimeResources.Language::localeCode).toList(),
                ZONES, DATES, TIMES, NUMBERS, THEMES, DENSITIES, SIZES);
    }

    @Transactional
    public View updateDefaults(Change change, String actor) {
        var row = defaultLanguage.lockSettings();
        requireVersion(row, change.expectedVersion());
        var before = toDto(row.values());
        var updated = change(before, change);
        if (updated.locale() == null) {
            throw new WmsFieldException(INVALID, "locale");
        }
        if (!updated.equals(before)) {
            var now = OffsetDateTime.now(ZoneOffset.UTC);
            if (!Objects.equals(before.locale(), updated.locale())) {
                defaultLanguage.switchCatalog(updated.locale(), actor, now);
            }
            row.update(toModel(updated));
            preferences.flush();
            audit.recordManagementSuccess("SYSTEM_DEFAULTS_UPDATED", "SYSTEM_PREFERENCE", row.getId(), actor, now,
                    Map.of("before", before, "after", updated));
        }
        return view(row, baseline());
    }

    @Transactional
    public View updatePersonal(long userId, Change change) {
        var row = preferences.findByUserId(userId).orElse(null);
        requireVersion(row, change.expectedVersion());
        Values updated = change(row == null ? EMPTY : toDto(row.values()), change);
        if (row == null && EMPTY.equals(updated)) return view(null, defaults().effective());
        if (row == null) {
            row = new PreferenceEntity(userId);
            row.update(toModel(updated));
            row = preferences.saveAndFlush(row);
        } else {
            row.update(toModel(updated));
            preferences.flush();
        }
        return view(row, defaults().effective());
    }

    @Transactional
    public View reset(long userId, Reset reset) {
        var row = preferences.findByUserId(userId).orElse(null);
        requireVersion(row, reset.expectedVersion());
        if (row != null) {
            // 保留版本行，旧页面不能在重置后覆盖新的配置。
            row.update(toModel(EMPTY));
            preferences.flush();
        }
        return view(row, defaults().effective());
    }

    private PreferenceEntity systemRow() {
        return preferences.findByUserIdIsNull()
                .orElseThrow(() -> new IllegalStateException("缺少系统偏好数据，请执行阶段 4 SQL"));
    }

    private Values baseline() {
        return new Values(locales.baseLocale(), "UTC", "medium", "locale", "locale", "system", "comfortable", 20);
    }

    private View view(PreferenceEntity row, Values parent) {
        var values = row == null ? EMPTY : toDto(row.values());
        return new View(version(row), values, new Values(
                chooseLocale(values.locale(), parent.locale()),
                or(values.timeZone(), parent.timeZone()), or(values.dateFormat(), parent.dateFormat()),
                or(values.timeFormat(), parent.timeFormat()), or(values.numberFormat(), parent.numberFormat()),
                or(values.theme(), parent.theme()), or(values.density(), parent.density()),
                or(values.defaultPageSize(), parent.defaultPageSize())));
    }

    private static PreferenceValues toModel(Values values) {
        return new PreferenceValues(values.locale(), values.timeZone(), values.dateFormat(), values.timeFormat(),
                values.numberFormat(), values.theme(), values.density(), values.defaultPageSize());
    }

    private static Values toDto(PreferenceValues values) {
        return new Values(values.locale(), values.timeZone(), values.dateFormat(), values.timeFormat(),
                values.numberFormat(), values.theme(), values.density(), values.defaultPageSize());
    }

    private String chooseLocale(String value, String fallback) {
        return value != null && value.equals(locales.effectiveLocale(value)) ? value : fallback;
    }

    private static <T> T or(T value, T fallback) {
        return value == null ? fallback : value;
    }

    private static void requireVersion(PreferenceEntity row, String expected) {
        if (!Objects.equals(version(row), expected)) throw new WmsException(STALE);
    }

    private static String version(PreferenceEntity row) {
        return row == null ? null : row.getVersion().toString();
    }

    private Values change(Values old, Change change) {
        Values set = or(change.values(), EMPTY);
        List<Field> inherit = or(change.inherit(), List.of());
        Options options = options();
        return new Values(
                apply(Field.locale, old.locale(), set.locale(), inherit, options.locales()),
                apply(Field.timeZone, old.timeZone(), set.timeZone(), inherit, options.timeZones()),
                apply(Field.dateFormat, old.dateFormat(), set.dateFormat(), inherit, options.dateFormats()),
                apply(Field.timeFormat, old.timeFormat(), set.timeFormat(), inherit, options.timeFormats()),
                apply(Field.numberFormat, old.numberFormat(), set.numberFormat(), inherit, options.numberFormats()),
                apply(Field.theme, old.theme(), set.theme(), inherit, options.themes()),
                apply(Field.density, old.density(), set.density(), inherit, options.densities()),
                apply(Field.defaultPageSize, old.defaultPageSize(), set.defaultPageSize(), inherit, options.pageSizes()));
    }

    private static <T> T apply(Field field, T old, T value, List<Field> inherit, Collection<T> allowed) {
        boolean clear = inherit.contains(field);
        if (value != null && (clear || !allowed.contains(value))) {
            throw new WmsFieldException(INVALID, field.name());
        }
        return clear ? null : or(value, old);
    }
}
