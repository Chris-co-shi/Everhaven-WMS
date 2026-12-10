package com.everhaven.wms.config;

import com.everhaven.wms.Application;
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
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.time.LocalDate;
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
        jdbc.update("insert into auth_user_role(user_id,role_id,granted_by) select ?,id,'SYSTEM' from auth_role where code='SYSTEM_ADMIN'",
                Long.parseLong(accountId));
        verifyMenuContract(token, key);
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
        var translated = body(request("PUT", "/i18n/messages/" + key + ".a/translations/" + locale,
                Map.of("expectedVersion", updated.get("version").asString(), "messageText", decimal), token), 200, "success");
        assertEquals(decimal.toPlainString(), translated.get("translations").get(0).get("messageText").asString());
        assertEquals("\"0.000000000000000001\"", json.writeValueAsString(new BigDecimal("1E-18")));
        var category = body(request("POST", "/uom-category/save", Map.of("code", key, "name", "Unit"), token), 200, "success");
        var categoryEdit = Map.of("code", key, "name", "Updated", "id", category.get("id").asString(),
                "revision", category.get("revision").asInt());
        var saved = body(request("POST", "/uom-category/save", categoryEdit, token), 200, "success");
        assertEquals(category.get("revision").asInt() + 1, saved.get("revision").asInt());
        body(request("POST", "/uom-category/save", categoryEdit, token), 200, "UOM_CATEGORY_STALE");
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
        var builder = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path));
        boolean cookieRoute = List.of("/auth/login", "/auth/refresh", "/auth/logout").contains(path);
        if (cookieRoute) {
            builder.header("X-WMS-CSRF", "1");
            if (refreshCookie != null) builder.header("Cookie", refreshCookie);
        }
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
        if (path.startsWith("/i18n/") || path.startsWith("/uom-category/") ||
                path.startsWith("/auth/admin/users/") || path.startsWith("/auth/admin/menus") ||
                path.startsWith("/auth/me") || cookieRoute) {
            var data = response.body().isBlank() ? null : json.readTree(response.body());
            if (cookieRoute && data != null && data.path("data") instanceof tools.jackson.databind.node.ObjectNode issued
                    && issued.has("accessToken")) issued.put("accessToken", "redacted");
            Object safePayload = path.equals("/auth/login")
                    ? Map.of("username", "redacted", "password", "redacted") : payload;
            exchanges.add(new WireExchange(method, path, safePayload, response.statusCode(), data));
        }
        return response;
    }
}
