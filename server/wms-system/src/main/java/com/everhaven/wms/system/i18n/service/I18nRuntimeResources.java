package com.everhaven.wms.system.i18n.service;

import com.everhaven.i18n.model.I18nBundle;
import com.everhaven.i18n.runtime.I18nChangedEvent;
import com.everhaven.i18n.runtime.I18nLocalePolicy;
import com.everhaven.i18n.runtime.I18nRuntimeService;
import com.everhaven.wms.system.i18n.repository.LocaleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/** 提供客户端语言目录及按实际语言和资源范围缓存的运行时快照。 */
@Service
@RequiredArgsConstructor
public class I18nRuntimeResources {
    private static final long TTL = Duration.ofMinutes(2).toNanos();
    private static final Set<String> BOOTSTRAP_KEYS = Set.of(
            "navigation.signin", "theme.mode", "theme.light", "theme.dark", "theme.system", "locale.mode",
            "common.loading", "common.requestfailed", "common.authentication", "common.forbidden",
            "common.notfound", "common.unknownwrite", "common.saving", "system.common.retry",
            "auth.layout.herotitle", "auth.layout.herodescription", "auth.login.welcome",
            "auth.login.description", "auth.login.changedescription", "auth.login.usernameplaceholder",
            "auth.login.passwordplaceholder", "auth.login.passwordcasesensitive", "auth.login.usernamerequired",
            "auth.login.usernametoolong", "auth.login.passwordrequired", "auth.login.newpasswordlength",
            "auth.username", "auth.password", "auth.logoutunconfirmed", "auth.temporarypassword",
            "auth.newpassword", "auth.changepassword", "auth.backtosignin", "auth.changed");

    private final I18nRuntimeService runtime;
    private final I18nLocalePolicy locales;
    private final LocaleRepository directory;
    private volatile Map<CacheKey, Cached> cache = new ConcurrentHashMap<>();

    /** 客户端可选择的已启用语言及其展示信息。 */
    public record Language(String localeCode, String displayName, String nativeName,
                           boolean defaultLocale, int sortOrder) {}

    /** 应用资源范围，公开资源使用固定白名单。 */
    public enum Scope { BOOTSTRAP, APPLICATION }

    /** 缓存以实际语言及资源范围隔离。 */
    private record CacheKey(String locale, Scope scope) {}

    /** 记录快照和单调时钟下的过期点。 */
    private record Cached(I18nBundle bundle, long expiresAt) {}

    public List<Language> languages() {
        return directory.findAllByDeletedFalseOrderBySortOrderAscLocalCodeAsc().stream()
                .filter(locale -> locale.getEnabled())
                .map(locale -> new Language(locale.getLocalCode(), locale.getDisplayName(),
                        locale.getNativeName(), locale.getDefaultLocale(), locale.getSortOrder()))
                .toList();
    }

    /** 语言解析和 Bundle 构建共享同一个数据库快照。 */
    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public I18nBundle bundle(String requestedLocale, Scope scope) {
        var snapshotCache = cache;
        String effective = locales.effectiveLocale(requestedLocale);
        if (snapshotCache.size() >= 256) {
            snapshotCache.entrySet().removeIf(entry -> System.nanoTime() - entry.getValue().expiresAt() >= 0);
        }
        var key = new CacheKey(effective, scope);
        Cached cached = snapshotCache.get(key);
        if (cached == null || System.nanoTime() - cached.expiresAt() >= 0) {
            // TTL 起点取读取前。提交后替换整张表，旧请求只能写入旧表。
            long start = System.nanoTime();
            I18nBundle bundle = runtime.load(effective);
            if (scope == Scope.BOOTSTRAP) {
                var messages = bundle.messages().entrySet().stream()
                        .filter(entry -> BOOTSTRAP_KEYS.contains(entry.getKey()))
                        .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue));
                bundle = new I18nBundle(effective, bundle.effectiveLocale(), messages);
            }
            cached = new Cached(bundle, start + TTL);
            if (snapshotCache.size() < 256) {
                var loaded = cached;
                cached = snapshotCache.compute(key, (ignored, previous) ->
                        previous != null && previous.expiresAt() > loaded.expiresAt() ? previous : loaded);
            }
        }
        return new I18nBundle(requestedLocale, cached.bundle().effectiveLocale(), cached.bundle().messages());
    }

    /** Framework 消息事件已经在写入事务成功提交后发出。 */
    @EventListener
    public void messagesChanged(I18nChangedEvent event) {
        cache = new ConcurrentHashMap<>();
    }

    /** 目录变更影响实际语言选择和所有候选回退链。 */
    @TransactionalEventListener
    public void localesChanged(LocaleManagementService.LocaleCatalogChanged event) {
        cache = new ConcurrentHashMap<>();
    }
}
