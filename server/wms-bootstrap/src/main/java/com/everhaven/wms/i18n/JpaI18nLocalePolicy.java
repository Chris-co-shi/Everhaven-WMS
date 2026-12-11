package com.everhaven.wms.i18n;

import com.everhaven.i18n.runtime.I18nLocalePolicy;
import com.everhaven.i18n.validation.I18nRules;
import com.everhaven.wms.common.error.WmsException;
import com.everhaven.wms.system.i18n.entity.LocaleEntity;
import com.everhaven.wms.system.i18n.repository.LocaleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import static com.everhaven.wms.system.i18n.error.SystemErrorCode.LOCALE_NOT_FOUND;

/**
 * 根据 WMS 语言目录决定消息解析和翻译管理使用的语言。
 * 对语言标签先做规范化。运行时只选用已启用且未删除的语言，其余请求使用默认语言。
 * 翻译管理允许为已停用但仍保留的语言维护译文。
 */
@Component
@RequiredArgsConstructor
public final class JpaI18nLocalePolicy implements I18nLocalePolicy {
    private final LocaleRepository localeRepository;

    @Override
    public String requireLocale(String localeCode) {
        String normalized = I18nRules.localeCode(localeCode);
        if (!localeRepository.existsByLocalCodeAndDeletedFalse(normalized)) {
            throw new WmsException(LOCALE_NOT_FOUND);
        }
        return normalized;
    }

    @Override
    public String effectiveLocale(String requestedLocale) {
        String normalized;
        try {
            normalized = I18nRules.localeCode(requestedLocale);
        } catch (IllegalArgumentException exception) {
            return baseLocale();
        }
        boolean enabled = localeRepository.existsByLocalCodeAndEnabledTrueAndDeletedFalse(normalized);
        return enabled ? normalized : baseLocale();
    }

    @Override
    public String baseLocale() {
        LocaleEntity locale = localeRepository.findByDefaultLocaleAndEnabled(true, true);
        if (locale == null) {
            throw new IllegalStateException("WMS 缺少已启用且未删除的默认语言");
        }
        return locale.getLocalCode();
    }
}
