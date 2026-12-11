package com.everhaven.wms.config;

import com.everhaven.i18n.model.I18nMessage;
import com.everhaven.i18n.model.I18nMessageAggregate;
import com.everhaven.i18n.model.I18nTranslation;
import com.everhaven.i18n.store.I18nStoreWriteException;
import com.everhaven.i18n.transaction.I18nUnitOfWork;
import com.everhaven.wms.Application;
import com.everhaven.wms.system.i18n.repository.I18nMessageRepository;
import com.everhaven.wms.system.i18n.dto.LocaleManagementRequests.UpdateLocale;
import com.everhaven.wms.system.i18n.service.LocaleManagementService;
import com.everhaven.wms.common.web.RequestCorrelation;
import com.everhaven.wms.system.auth.service.AuthAccountService;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.servers.Server;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.Duration;
import java.util.ArrayList;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/** 通过环回 HTTP 与隔离 PostgreSQL 导出公共契约，核验成功、拒绝及精度。 */
@SpringBootTest(classes = {Application.class, WebContractTest.ExportConfiguration.class},
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "server.address=127.0.0.1", "spring.datasource.url=${WMS_AUTH_TEST_JDBC_URL}",
        "spring.datasource.username=${WMS_AUTH_TEST_JDBC_USER}", "spring.datasource.password=${WMS_AUTH_TEST_JDBC_PASSWORD}",
        "WMS_JWT_SECRET=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=", "wms.id.worker-id=2", "wms.id.data-center-id=0",
        "springdoc.use-fqn=true", "springdoc.override-with-generic-response=false",
        "springdoc.default-produces-media-type=application/json", "springdoc.writer-with-order-by-keys=true"
})
@EnabledIfEnvironmentVariable(named = "WMS_AUTH_TEST_JDBC_URL", matches = "jdbc:postgresql:.*")
class WebContractTest {
    /** 只在契约测试中开放文档读取，业务路由仍通过应用过滤链。 */
    @TestConfiguration(proxyBeanMethods = false)
    static class ExportConfiguration {
        @Bean
        @Order(0)
        SecurityFilterChain docs(HttpSecurity http) throws Exception {
            return http.securityMatcher("/v3/api-docs").authorizeHttpRequests(a -> a.anyRequest().permitAll()).build();
        }

        @Bean
        ContractDescription contracts() {
            return new ContractDescription();
        }

        @Bean
        OpenAPI description() {
            return new OpenAPI().servers(List.of(new Server().url("/")));
        }
    }

    @LocalServerPort int port;
    @Autowired JsonMapper json;
    @Autowired JdbcTemplate jdbc;
    @Autowired AuthAccountService accounts;
    @Autowired com.everhaven.i18n.management.I18nManagementService messages;
    @Autowired I18nUnitOfWork i18nWork;
    @Autowired I18nMessageRepository messageRows;
    @Autowired LocaleManagementService localeManagement;
    @Autowired org.springframework.transaction.PlatformTransactionManager transactions;
    private final List<WireExchange> exchanges = new ArrayList<>();
    private String refreshCookie;

    /** 可复核的非敏感 HTTP 样本，仅记录选定业务请求及其响应。 */
    private record WireExchange(String method, String path, Object request, int status, JsonNode response) {}

    private final HttpClient client = HttpClient.newHttpClient();

    @Test
    void exportOpenApi() throws Exception {
        var response = request("GET", "/v3/api-docs", null, null);
        assertEquals(200, response.statusCode());
        var paths = json.readTree(response.body()).get("paths");
        for (String path : List.of("/i18n/messages/page", "/auth/me", "/auth/me/menus", "/auth/admin/menus")) {
            assertTrue(paths.has(path), path);
        }
        Files.writeString(Path.of("target/openapi.json"), response.body());
    }

    @Test
    void verifyWireContract() throws Exception {
        String key = "contract." + UUID.randomUUID();
        String password = UUID.randomUUID().toString();
        var account = accounts.create(key, "Contract", password, "TEST");
        try {
            verifyAccountContract(key, password, account.id());
        } finally {
            jdbc.update("delete from auth_user_role where user_id=?", Long.parseLong(account.id()));
        }
    }

    /**
     * 使用真实 PostgreSQL 验证聚合 CAS、受控译文写入、事务回滚及通知时机。
     * 不调用 HTTP 样本记录器，避免改变公共契约快照。
     */
    @Test
    void verifyI18nAggregatePersistence() throws Exception {
        String key = "aggregate." + UUID.randomUUID();
        try {
            var locales = jdbc.queryForList("""
                    select locale_code from i18n_locale where enabled and not deleted order by locale_code limit 2
                    """, String.class);
            assertEquals(2, locales.size());
            String firstLocale = locales.get(0);
            String secondLocale = locales.get(1);
            var definition = new I18nMessage(key, "Aggregate probe", true);
            var initial = new I18nMessageAggregate(definition, List.of(
                    new I18nTranslation(key, firstLocale, "Initial"),
                    new I18nTranslation(key, secondLocale, "Historical")));

            var createBarrier = new CyclicBarrier(2);
            Callable<String> create = () -> {
                createBarrier.await(10, TimeUnit.SECONDS);
                try {
                    i18nWork.writeManagement(context -> context.store().create(initial));
                    return "SUCCESS";
                } catch (I18nStoreWriteException failure) {
                    return failure.reason().name();
                }
            };
            try (var workers = Executors.newFixedThreadPool(2)) {
                var a = workers.submit(create);
                var b = workers.submit(create);
                assertEquals(java.util.Set.of("SUCCESS", "DUPLICATE_KEY"),
                        java.util.Set.of(a.get(30, TimeUnit.SECONDS), b.get(30, TimeUnit.SECONDS)));
            }

            var updateBarrier = new CyclicBarrier(2);
            Callable<String> replace = () -> {
                // 同一个版本的两个竞争者，仅译文改变；移除不再需要的第二语言译文。
                var desired = new I18nMessageAggregate(definition, List.of(
                        new I18nTranslation(key, firstLocale, "Winner")));
                updateBarrier.await(10, TimeUnit.SECONDS);
                try {
                    i18nWork.writeManagement(context -> context.store().replace(desired, 1));
                    return "SUCCESS";
                } catch (I18nStoreWriteException failure) {
                    return failure.reason().name();
                }
            };
            try (var workers = Executors.newFixedThreadPool(2)) {
                var a = workers.submit(replace);
                var b = workers.submit(replace);
                assertEquals(java.util.Set.of("SUCCESS", "VERSION_CONFLICT"),
                        java.util.Set.of(a.get(30, TimeUnit.SECONDS), b.get(30, TimeUnit.SECONDS)));
            }
            var current = i18nWork.readManagement(store -> store.findAggregate(key).orElseThrow());
            assertEquals(2L, current.version());
            assertEquals(List.of(new I18nTranslation(key, firstLocale, "Winner")), current.value().translations());

            var notifications = new AtomicInteger();
            var transaction = new org.springframework.transaction.support.TransactionTemplate(transactions);
            transaction.executeWithoutResult(status -> {
                assertEquals(2L, messageRows.findMessageSummary(key).orElseThrow().getRevision());
                i18nWork.writeManagement(context -> {
                    var next = new I18nMessageAggregate(new I18nMessage(key, "Next context", true), List.of(
                            new I18nTranslation(key, firstLocale, "Next"),
                            new I18nTranslation(key, secondLocale, "Restored")));
                    var saved = context.store().replace(next, 2);
                    context.afterCommit(notifications::incrementAndGet);
                    assertEquals(3L, saved.version());
                    assertEquals(saved, context.store().findAggregate(key).orElseThrow());
                    assertEquals(3L, messageRows.findMessageSummary(key).orElseThrow().getRevision());
                    assertEquals("Next context", messageRows.findMessageSummary(key).orElseThrow().getContext());
                    assertEquals(0, notifications.get());
                    return saved;
                });
                assertEquals(0, notifications.get());
            });
            assertEquals(1, notifications.get());

            // 由隔离测试库强制拒绝一次译文更新，验证此前的 CAS 也会回滚。
            long messageId = jdbc.queryForObject("select id from i18n_message where message_key = ?", Long.class, key);
            var beforeFailure = i18nWork.readManagement(store -> store.findAggregate(key).orElseThrow());
            jdbc.execute("""
                    alter table i18n_translation add constraint test_reject_aggregate_translation
                    check (message_id <> %d or message_text <> 'Rejected probe') not valid
                    """.formatted(messageId));
            try {
                var rejected = new I18nMessageAggregate(new I18nMessage(key, "Must roll back", false), List.of(
                        new I18nTranslation(key, firstLocale, "Rejected probe")));
                assertThrows(org.springframework.dao.DataIntegrityViolationException.class, () ->
                        i18nWork.writeManagement(context -> {
                            context.afterCommit(notifications::incrementAndGet);
                            return context.store().replace(rejected, 3);
                        }));
                assertEquals(beforeFailure, i18nWork.readManagement(store -> store.findAggregate(key).orElseThrow()));
                assertEquals(1, notifications.get());
            } finally {
                jdbc.execute("alter table i18n_translation drop constraint test_reject_aggregate_translation");
            }
            // 历史版本和上限保护保持原样，不能溢出或修改译文。
            jdbc.update("update i18n_message set revision = 0 where id = ?", messageId);
            var legacy = i18nWork.writeManagement(context -> context.store().replace(beforeFailure.value(), 0));
            assertEquals(1L, legacy.version());
            assertEquals(1L, messageRows.findMessageSummary(key).orElseThrow().getRevision());
            jdbc.update("update i18n_message set revision = ? where id = ?", Long.MAX_VALUE, messageId);
            var exhausted = assertThrows(I18nStoreWriteException.class, () ->
                    i18nWork.writeManagement(context -> context.store().replace(beforeFailure.value(), Long.MAX_VALUE)));
            assertEquals(I18nStoreWriteException.Reason.VERSION_EXHAUSTED, exhausted.reason());
            assertEquals(Long.MAX_VALUE, messageRows.findMessageSummary(key).orElseThrow().getRevision());
        } finally {
            // 仅清理本测试的随机消息，避免极限版本数据影响其他 HTTP 契约测试。
            jdbc.update("""
                    delete from i18n_translation where message_id in
                        (select id from i18n_message where message_key = ?)
                    """, key);
            jdbc.update("delete from i18n_message where message_key = ?", key);
        }
    }

    /** 两次首次保存都读到不存在的个人配置，再由真实唯一约束决定胜者。 */
    @Test
    void verifyConcurrentInitialPreferences() throws Exception {
        String username = "pref." + UUID.randomUUID();
        String password = UUID.randomUUID().toString();
        var account = accounts.create(username, "Preference race", password, "TEST");
        long userId = Long.parseLong(account.id());
        var login = body(request("POST", "/auth/login", Map.of("username", username, "password", password), null),
                200, "success");
        String token = login.get("accessToken").asString();
        var transaction = new org.springframework.transaction.support.TransactionTemplate(transactions);
        var patch = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/system/preferences/me"))
                .header("Authorization", "Bearer " + token)
                .header("Content-Type", "application/json")
                .timeout(Duration.ofSeconds(30))
                .method("PATCH", HttpRequest.BodyPublishers.ofString("{\"values\":{\"theme\":\"dark\"}}"))
                .build();
        try (var workers = Executors.newFixedThreadPool(2)) {
            // SHARE 锁仅用于测试：读不受阻，两个 INSERT 必须都等待后才放行。
            var futures = transaction.execute(status -> {
                jdbc.execute("lock table system_preference in share mode");
                var first = workers.submit(() -> client.send(patch, HttpResponse.BodyHandlers.ofString()));
                var second = workers.submit(() -> client.send(patch, HttpResponse.BodyHandlers.ofString()));
                long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(15);
                long waiting;
                do {
                    waiting = jdbc.queryForObject("""
                            select count(*) from pg_locks
                            where relation = 'system_preference'::regclass
                              and mode = 'RowExclusiveLock' and not granted
                            """, Long.class);
                    if (waiting >= 2) break;
                    java.util.concurrent.locks.LockSupport.parkNanos(TimeUnit.MILLISECONDS.toNanos(25));
                } while (System.nanoTime() < deadline);
                assertEquals(2L, waiting, "两个真实插入必须都进入竞争");
                return List.of(first, second);
            });
            var codes = new java.util.HashSet<String>();
            for (var future : futures) {
                var response = future.get(30, TimeUnit.SECONDS);
                assertEquals(200, response.statusCode());
                codes.add(json.readTree(response.body()).get("code").asString());
            }
            assertEquals(java.util.Set.of("success", "DATA_VERSION_CONFLICT"), codes);
            assertEquals(1L, jdbc.queryForObject("select count(*) from system_preference where user_id = ?",
                    Long.class, userId));
            assertEquals("dark", jdbc.queryForObject("select theme from system_preference where user_id = ?",
                    String.class, userId));
            assertEquals(account.id(), jdbc.queryForObject("select created_by from system_preference where user_id = ?",
                    String.class, userId));
        } finally {
            jdbc.update("delete from system_preference where user_id = ?", userId);
        }
    }

    /** 默认语言唯一索引、版本及显式审计在状态操作封装后保持一致。 */
    @Test
    void verifyLocaleDefaultSwitch() {
        var transaction = new org.springframework.transaction.support.TransactionTemplate(transactions);
        transaction.executeWithoutResult(status -> {
            var all = localeManagement.list();
            var previous = all.stream().filter(row -> row.defaultLocale()).findFirst().orElseThrow();
            var next = all.stream().filter(row -> row.enabled() && !row.defaultLocale()).findFirst().orElseThrow();
            var saved = localeManagement.update(Long.parseLong(next.id()),
                    new UpdateLocale(next.displayName(), next.nativeName(), true, true, next.sortOrder(), next.version()),
                    "TEST_DEFAULT_SWITCH");
            assertTrue(saved.defaultLocale());
            assertEquals(next.version() + 1, saved.version());
            var demoted = localeManagement.get(Long.parseLong(previous.id()));
            assertFalse(demoted.defaultLocale());
            assertEquals(previous.version() + 1, demoted.version());
            assertEquals(1L, jdbc.queryForObject("select count(*) from i18n_locale where is_default", Long.class));
            assertEquals("TEST_DEFAULT_SWITCH", jdbc.queryForObject("select updated_by from i18n_locale where id = ?",
                    String.class, Long.parseLong(previous.id())));
            localeManagement.delete(Long.parseLong(previous.id()), demoted.version(), "TEST_DEFAULT_SWITCH");
            assertTrue(jdbc.queryForObject("select deleted from i18n_locale where id = ?", Boolean.class,
                    Long.parseLong(previous.id())));
            status.setRollbackOnly();
        });
        assertEquals(1L, jdbc.queryForObject("select count(*) from i18n_locale where is_default and enabled and not deleted",
                Long.class));
    }

    private void verifyAccountContract(String key, String password, String accountId) throws Exception {
        var login = body(request("POST", "/auth/login", Map.of("username", key, "password", password), null), 200, "success");
        String token = login.get("accessToken").asString();
        var page = Map.of("params", Map.of("keyword", key), "pageNo", 1, "pageSize", 1);
        assertFalse(login.has("refreshToken"));
        var me = body(request("GET", "/auth/me", null, token), 200, "success");
        assertEquals(accountId, me.get("id").asString());
        assertTrue(me.get("permissions").isEmpty());
        body(request("GET", "/auth/me/menus", null, token), 200, "success");
        assertEquals(403, request("GET", "/auth/admin/menus", null, token).statusCode());
        assertEquals(401, request("POST", "/i18n/messages/page", page, null).statusCode());
        assertEquals(403, request("POST", "/i18n/messages", Map.of("messageKey", key), token).statusCode());
        assertEquals(403, request("PATCH", "/system/preferences/defaults", Map.of(), token).statusCode());
        assertEquals(401, request("GET", "/i18n/runtime/bundle", null, null).statusCode());
        assertFalse(body(request("GET", "/i18n/runtime/locales", null, null), 200, "success").isEmpty());
        body(request("GET", "/system/preferences/startup", null, null), 200, "success");
        var bootstrap = body(request("GET", "/i18n/runtime/bootstrap", null, null), 200, "success");
        assertTrue(bootstrap.get("messages").has("auth.username"));
        assertFalse(bootstrap.get("messages").has("navigation.messages"));
        jdbc.update("insert into auth_user_role(user_id,role_id,granted_by) select ?,id,'SYSTEM' from auth_role where code='SYSTEM_ADMIN'",
                Long.parseLong(accountId));
        verifyMenuContract(token, key);
        verifyPreferencesContract(token);
        body(request("POST", "/i18n/messages", Map.of("messageKey", key + ".b"), token), 200, "success");
        body(request("POST", "/i18n/messages", Map.of("messageKey", key + ".a"), token), 200, "success");
        long version = 9007199254740993L;
        jdbc.update("update i18n_message set revision=? where message_key=?", version, key + ".a");
        var first = body(request("POST", "/i18n/messages/page", page, token), 200, "success");
        assertEquals(2, first.get("total").asInt());
        assertEquals(2, first.get("totalPages").asInt());
        var row = first.get("records").get(0);
        assertEquals(key + ".a", row.get("messageKey").asString());
        assertTrue(row.get("context").isNull());
        assertTrue(row.get("version").isString());
        assertEquals(Long.toString(version), row.get("version").asString());
        var second = body(request("POST", "/i18n/messages/page",
                Map.of("params", page.get("params"), "pageNo", 2, "pageSize", 1), token), 200, "success");
        assertEquals(key + ".b", second.get("records").get(0).get("messageKey").asString());
        var edit = Map.of("expectedVersion", row.get("version").asString(), "enabled", true,
                "context", LocalDate.of(2026, 12, 10));

        var updated = body(request("PUT", "/i18n/messages/" + key + ".a", edit, token), 200, "success");
        assertEquals("2026-12-10", updated.get("context").asString());
        assertEquals(Long.toString(version + 1), updated.get("version").asString());
        body(request("PUT", "/i18n/messages/" + key + ".a", edit, token), 409, "framework.i18n.stale_version");
        body(request("POST", "/i18n/locales/page", Map.of("pageNo", 1, "pageSize", 101), token), 400, "request.validation_failed");
        var errors = body(request("POST", "/i18n/locales",
                Map.of("localeCode", "en", "displayName", "", "nativeName", "English"), token), 200, "LOCALE_INVALID");
        assertEquals("displayName", errors.get("violations").get(0).get("field").asString());
        // 现有译文接口传递原文，真实核对 HTTP 字符串精度；业务数量的精度规则由将来的业务字段定义。
        var decimal = new BigDecimal("9007199254740993.0000000000000000100");
        String locale = jdbc.queryForObject("select locale_code from i18n_locale where enabled and not deleted order by sort_order limit 1", String.class);
        String bundlePath = "/i18n/runtime/bundle?locale=" + locale;
        var bundleResponse = request("GET", bundlePath, null, token);
        var resource = body(bundleResponse, 200, "success");
        assertEquals(locale, resource.get("effectiveLocale").asString());
        assertEquals(key + ".a", resource.get("messages").get(key + ".a").asString());
        assertTrue(bundleResponse.headers().firstValue("Cache-Control").orElseThrow().contains("private"));
        String etag = bundleResponse.headers().firstValue("ETag").orElseThrow();
        assertEquals(304, request("GET", bundlePath, null, token, etag).statusCode());
        var translated = body(request("PUT", "/i18n/messages/" + key + ".a/translations/" + locale,
                Map.of("expectedVersion", updated.get("version").asString(), "messageText", decimal), token), 200, "success");
        var changedBundle = request("GET", bundlePath, null, token, etag);
        assertNotEquals(etag, changedBundle.headers().firstValue("ETag").orElseThrow());
        assertEquals(decimal.toPlainString(), body(changedBundle, 200, "success").get("messages").get(key + ".a").asString());
        assertEquals(decimal.toPlainString(), translated.get("translations").get(0).get("messageText").asString());
        verifyRuntimeFallback(token, key + ".a", locale, decimal.toPlainString(),
                translated.get("version").asLong(), changedBundle.headers().firstValue("ETag").orElseThrow());
        assertEquals("\"0.000000000000000001\"", json.writeValueAsString(new BigDecimal("1E-18")));
        var category = body(request("POST", "/uom-category/save", Map.of("code", key, "name", "Unit"), token), 200, "success");
        var categoryEdit = Map.of("code", key, "name", "Updated", "id", category.get("id").asString(),
                "revision", category.get("revision").asInt());
        var saved = body(request("POST", "/uom-category/save", categoryEdit, token), 200, "success");
        assertEquals(category.get("revision").asInt() + 1, saved.get("revision").asInt());
        body(request("POST", "/uom-category/save", categoryEdit, token), 200, "UOM_CATEGORY_STALE");
        var duplicate = body(request("POST", "/uom-category/save", Map.of("code", key, "name", "Unit"), token),
                200, "UOM_CATEGORY_CODE_EXISTS");
        assertEquals("code", duplicate.get("violations").get(0).get("field").asString());
        // 绕开应用层查重，验证数据库约束本身拒绝相同业务编码。
        long duplicateId = -Long.parseLong(category.get("id").asString());
        try {
            var conflict = assertThrows(DuplicateKeyException.class, () -> jdbc.update(
                    "insert into uom_category(id,code,name,revision) values (?,?,?,?)",
                    duplicateId, key, "Duplicate", 0));
            assertTrue(conflict.getMostSpecificCause().getMessage().contains("uq_uom_category_code"));
        } finally {
            jdbc.update("delete from uom_category where id=? and code=?", duplicateId, key);
        }
        var secondCategory = body(request("POST", "/uom-category/save", Map.of("code", key + ".2", "name", "Unit"), token),
                200, "success");
        var categoryPage = body(request("POST", "/uom-category/page", Map.of("pageNo", 1, "pageSize", 1,
                "params", Map.of("keyword", key.toUpperCase(java.util.Locale.ROOT), "sortBy", "CODE",
                        "descending", true)), token), 200, "success");
        assertEquals(2, categoryPage.get("totalPages").asInt());
        assertEquals(secondCategory.get("id").asString(), categoryPage.get("records").get(0).get("id").asString());
        body(request("DELETE", "/uom-category/" + saved.get("id").asString() + "?expectedRevision=0",
                null, token), 200, "UOM_CATEGORY_STALE");
        var profile = body(request("GET", "/auth/admin/users/" + accountId, null, token), 200, "success");
        assertTrue(profile.get("id").isString());
        assertEquals(accountId, profile.get("id").asString());
        assertTrue(Long.parseLong(accountId) > 9007199254740991L);
        OffsetDateTime.parse(profile.get("createdAt").asString());
        assertFalse(body(request("POST", "/auth/refresh", null, null), 200, "success").has("refreshToken"));
        assertTrue(body(request("POST", "/auth/logout", null, null), 200, "success").isNull());
        assertEquals(401, request("POST", "/auth/refresh", null, null).statusCode());
        Files.writeString(Path.of("target/contract-exchanges.json"), json.writeValueAsString(exchanges));
    }

    private void verifyRuntimeFallback(String token, String key, String base, String text, long version,
                                       String tag) throws Exception {
        var transaction = new org.springframework.transaction.support.TransactionTemplate(transactions);
        transaction.executeWithoutResult(status -> {
            messages.saveTranslation(key, base, "Rollback probe", version);
            status.setRollbackOnly();
        });
        assertEquals(304, request("GET", "/i18n/runtime/bundle?locale=" + base, null, token, tag).statusCode());

        String newLocale = jdbc.queryForObject("""
                SELECT 'fr-' || code FROM generate_series(100, 999) AS code
                WHERE NOT EXISTS (SELECT FROM i18n_locale WHERE locale_code = 'fr-' || code)
                ORDER BY code LIMIT 1
                """, String.class);
        var created = body(request("POST", "/i18n/locales", Map.of("localeCode", newLocale,
                "displayName", "French", "nativeName", "Français"), token), 200, "success");
        jdbc.update("""
                INSERT INTO i18n_translation (id, message_id, locale_id, message_text)
                SELECT m.id, m.id, l.id, chr(9)
                FROM i18n_message m CROSS JOIN i18n_locale l
                WHERE m.message_key = ? AND l.locale_code = ?
                """, key, newLocale);
        String path = "/i18n/runtime/bundle?locale=" + newLocale;
        var active = body(request("GET", path, null, token), 200, "success");
        assertEquals(newLocale, active.get("requestedLocale").asString());
        assertEquals(newLocale, active.get("effectiveLocale").asString());
        assertEquals(text, active.get("messages").get(key).asString());
        body(request("PUT", "/i18n/locales/" + created.get("id").asString(), Map.of(
                "expectedVersion", created.get("version").asString(), "displayName", "French",
                "nativeName", "Français", "enabled", false, "defaultLocale", false, "sortOrder", 0),
                token), 200, "success");
        var fallback = body(request("GET", path, null, token), 200, "success");
        assertEquals(newLocale, fallback.get("requestedLocale").asString());
        assertEquals(base, fallback.get("effectiveLocale").asString());
        assertEquals(text, fallback.get("messages").get(key).asString());
    }

    private void verifyPreferencesContract(String token) throws Exception {
        String defaults = "/system/preferences/defaults";
        String personal = "/system/preferences/me";
        body(request("GET", "/system/preferences/options", null, token), 200, "success");
        var initial = body(request("GET", personal, null, token), 200, "success");
        assertTrue(initial.get("version").isNull());
        var previousDefaults = body(request("GET", defaults, null, token), 200, "success");
        var system = body(request("PATCH", defaults, Map.of("expectedVersion", previousDefaults.get("version").asString(),
                "values", Map.of("defaultPageSize", 50)), token), 200, "success");
        var update = Map.of("values", Map.of("theme", "dark"));
        var saved = body(request("PATCH", personal, update, token), 200, "success");
        assertEquals(50, saved.get("effective").get("defaultPageSize").asInt());
        assertEquals("dark", saved.get("overrides").get("theme").asString());
        body(request("PATCH", personal, update, token), 200, "DATA_VERSION_CONFLICT");
        var invalid = body(request("PATCH", personal, Map.of("expectedVersion", saved.get("version").asString(),
                "values", Map.of("timeZone", "Invalid/Zone")), token), 200, "system.preferences.invalid");
        assertEquals("timeZone", invalid.get("violations").get(0).get("field").asString());
        var reset = body(request("POST", personal + "/reset", Map.of("expectedVersion", saved.get("version").asString()),
                token), 200, "success");
        assertTrue(reset.get("overrides").get("theme").isNull());
        assertEquals(system.get("effective").get("theme"), reset.get("effective").get("theme"));
        body(request("PATCH", defaults, Map.of("expectedVersion", system.get("version").asString(),
                "inherit", List.of("defaultPageSize")), token), 200, "success");
    }

    private void verifyMenuContract(String token, String key) throws Exception {
        var me = body(request("GET", "/auth/me", null, token), 200, "success");
        assertTrue(me.get("permissions").valueStream().anyMatch(p -> p.asString().equals("system:menu:manage")));
        var menus = body(request("GET", "/auth/admin/menus", null, token), 200, "success");
        assertFalse(menus.isEmpty());
        var fields = Map.<String, Object>of("code", key.replace('.', '_'), "type", "GROUP",
                "messageKey", "navigation.administration", "sortOrder", 50, "visible", true, "enabled", true);
        var menu = body(request("POST", "/auth/admin/menus", fields, token), 201, "success");
        assertTrue(menu.get("id").isString());
        assertTrue(menu.get("routeName").isNull());
        var edit = new java.util.HashMap<>(fields);
        edit.put("version", menu.get("version").asInt());
        edit.put("visible", false);
        var saved = body(request("PUT", "/auth/admin/menus/" + menu.get("id").asString(), edit, token), 200, "success");
        assertFalse(saved.get("visible").asBoolean());
        assertEquals(menu.get("version").asInt() + 1, saved.get("version").asInt());
        body(request("PUT", "/auth/admin/menus/" + menu.get("id").asString(), edit, token), 200, "DATA_VERSION_CONFLICT");
        var navigation = body(request("GET", "/auth/me/menus", null, token), 200, "success");
        assertTrue(navigation.valueStream().anyMatch(item -> item.path("routeName").asString("").equals("menus")));
        assertFalse(navigation.valueStream().anyMatch(item -> item.get("id").equals(menu.get("id"))));
    }

    private JsonNode body(HttpResponse<String> response, int status, String code) {
        assertEquals(status, response.statusCode());
        var result = json.readTree(response.body());
        assertEquals(code, result.get("code").asString());
        assertTrue(result.get("message").isString());
        assertTrue(result.has("data"));
        return result.get("data");
    }

    private HttpResponse<String> request(String method, String path, Object payload, String token) throws Exception {
        return request(method, path, payload, token, null);
    }

    private HttpResponse<String> request(String method, String path, Object payload, String token, String etag) throws Exception {
        var builder = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path));
        boolean cookieRoute = List.of("/auth/login", "/auth/refresh", "/auth/logout").contains(path);
        if (cookieRoute) {
            builder.header("X-WMS-CSRF", "1");
            if (refreshCookie != null) builder.header("Cookie", refreshCookie);
        }
        if (etag != null) builder.header("If-None-Match", etag);
        if (token != null) builder.header("Authorization", "Bearer " + token);
        if (payload != null) builder.header("Content-Type", "application/json");
        var body = payload == null ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(json.writeValueAsString(payload));
        var response = client.send(builder.method(method, body).build(), HttpResponse.BodyHandlers.ofString());
        UUID.fromString(response.headers().firstValue(RequestCorrelation.HEADER).orElseThrow());
        if (cookieRoute) response.headers().firstValue("Set-Cookie").ifPresent(cookie -> {
            refreshCookie = cookie.substring(0, cookie.indexOf(';'));
            if (refreshCookie.equals("WMS_REFRESH=")) refreshCookie = null;
        });
        if (path.startsWith("/system/preferences/") || path.startsWith("/i18n/") || path.startsWith("/uom-category/") ||
                path.startsWith("/auth/admin/users/") || path.startsWith("/auth/admin/menus") ||
                path.startsWith("/auth/me") || cookieRoute) {
            var data = response.body().isBlank() ? null : json.readTree(response.body());
            if (cookieRoute && data != null && data.path("data") instanceof tools.jackson.databind.node.ObjectNode issued
                    && issued.has("accessToken")) issued.put("accessToken", "redacted");
            Object safePayload = path.equals("/auth/login")
                    ? Map.of("username", "redacted", "password", "redacted") : payload;
            exchanges.add(new WireExchange(method, URI.create(path).getPath(), safePayload, response.statusCode(), data));
        }
        return response;
    }
}
