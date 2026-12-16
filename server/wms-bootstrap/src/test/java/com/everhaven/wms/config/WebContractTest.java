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
import com.everhaven.wms.system.auth.service.AuthAdministratorProvisioning;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.servers.Server;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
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
import java.util.HashMap;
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
        "wms.masterdata.units-enabled=true", "springdoc.use-fqn=true", "springdoc.override-with-generic-response=false",
        "springdoc.default-produces-media-type=application/json", "springdoc.writer-with-order-by-keys=true"
})
@EnabledIfEnvironmentVariable(named = "WMS_AUTH_TEST_JDBC_URL", matches = "jdbc:postgresql:.*")
class WebContractTest {

    @BeforeAll
    static void disableSeededAdministrator(@Autowired JdbcTemplate jdbc) {
        // 恢复场景需要没有预置管理员可用，隔离库中只暂时停用这条种子账号。
        jdbc.update("update auth_user set enabled = false where username = 'admin'");
    }

    @AfterAll
    static void restoreSeededAdministrator(@Autowired JdbcTemplate jdbc) {
        jdbc.update("update auth_user set enabled = true where username = 'admin'");
    }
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
    @Autowired AuthAdministratorProvisioning administratorProvisioning;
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
        for (String path : List.of("/i18n/messages/page", "/auth/me", "/auth/me/menus")) {
            assertTrue(paths.has(path), path);
        }
        assertFalse(paths.has("/auth/admin/menus"));
        assertFalse(paths.has("/auth/admin/menus/{id}"));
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

    @Test
    void provisionsAndDelegatesSystemAdministratorThroughProductHttp() throws Exception {
        String password = UUID.randomUUID().toString();
        String temporary = UUID.randomUUID().toString();
        String firstName = "primary-" + UUID.randomUUID();
        String secondName = "second-" + UUID.randomUUID();
        String operatorName = "operator-" + UUID.randomUUID();
        long protectedRole = jdbc.queryForObject(
                "select id from auth_role where code = 'SYSTEM_ADMIN'", Long.class);
        long operatorRole = -860103L;
        String users = "/auth/admin/users";
        administratorProvisioning.provision(firstName, "首位管理员", temporary, 1440);
        try {
            String first = completeAndLogin(firstName, temporary, password);
            String firstId = body(administratorRequest("GET", "/auth/me", null, first), 200, "success")
                    .get("id").asString();
            String secondId = body(administratorRequest("POST", users,
                    Map.of("username", secondName, "displayName", "第二位管理员", "password", temporary), first),
                    201, "success").get("id").asString();
            String secondGrant = users + "/" + secondId + "/roles/" + protectedRole;
            body(administratorRequest("PUT", secondGrant, null, first),
                    200, "AUTH_ROLE_ACCOUNT_PASSWORD_CHANGE_REQUIRED");
            body(administratorRequest("PUT", users + "/" + secondId + "/enabled", Map.of("enabled", false), first),
                    200, "success");
            body(administratorRequest("PUT", secondGrant, null, first), 200, "AUTH_ROLE_ACCOUNT_DISABLED");
            body(administratorRequest("PUT", users + "/" + secondId + "/enabled", Map.of("enabled", true), first),
                    200, "success");
            completeAndLogin(secondName, temporary, password);

            String firstGrant = users + "/" + firstId + "/roles/" + protectedRole;
            body(administratorRequest("DELETE", firstGrant, null, first), 200, "AUTH_LAST_ADMINISTRATOR");
            var definition = body(administratorRequest("GET", "/auth/admin/roles/" + protectedRole, null, first),
                    200, "success");
            assertFalse(definition.get("apiManaged").asBoolean());
            body(administratorRequest("PUT", "/auth/admin/roles/" + protectedRole,
                    Map.of("name", "不应修改", "permissionCodes", List.of("auth:user:read")), first),
                    200, "AUTH_ROLE_NOT_API_MANAGED");
            body(administratorRequest("PUT", "/auth/admin/roles/" + protectedRole + "/enabled",
                    Map.of("enabled", false), first), 200, "AUTH_ROLE_NOT_API_MANAGED");

            String operatorId = body(administratorRequest("POST", users,
                    Map.of("username", operatorName, "displayName", "授权员样本", "password", temporary), first),
                    201, "success").get("id").asString();
            // 只为权限不足的反例准备存量授权员。第二位管理员完全经产品接口开通。
            jdbc.update("""
                    insert into auth_role (id, code, name, scope, api_managed, created_by, updated_by)
                    values (?, 'HTTP_GRANT_FIXTURE', '授权员样本', 'GLOBAL', true, 'TEST', 'TEST')
                    """, operatorRole);
            jdbc.update("""
                    insert into auth_role_permission (role_id, permission_id, scope)
                    select ?, id, scope from auth_permission
                    where scope = 'GLOBAL' and code in ('auth:role:grant', 'auth:user:reset-password', 'auth:user:set-enabled')
                    """, operatorRole);
            jdbc.update("insert into auth_user_role (user_id, role_id, granted_by) values (?, ?, 'TEST')",
                    Long.parseLong(operatorId), operatorRole);
            String operator = completeAndLogin(operatorName, temporary, password);
            assertEquals(403, administratorRequest("PUT", secondGrant, null, operator).statusCode());
            assertEquals(403, administratorRequest("DELETE", firstGrant, null, operator).statusCode());
            assertEquals(403, administratorRequest("POST", users + "/" + firstId + "/password-reset",
                    Map.of("newPassword", temporary), operator).statusCode());
            assertEquals(403, administratorRequest("PUT", users + "/" + firstId + "/enabled",
                    Map.of("enabled", false), operator).statusCode());

            body(administratorRequest("PUT", secondGrant, null, first), 200, "success");
            body(administratorRequest("PUT", secondGrant, null, first), 200, "success");
            assertEquals(1L, jdbc.queryForObject("""
                    select count(*) from auth_audit_event where event_type = 'ROLE_GRANTED' and target_id = ?
                    """, Long.class, secondId));
            String second = administratorToken(secondName, password);
            body(administratorRequest("GET", users + "/" + firstId, null, second), 200, "success");

            String operatorGrant = users + "/" + operatorId + "/roles/" + protectedRole;
            var start = new CyclicBarrier(3);
            try (var workers = Executors.newFixedThreadPool(3)) {
                var grant = workers.submit(() -> {
                    start.await(5, TimeUnit.SECONDS);
                    return administratorRequest("PUT", operatorGrant, null, first);
                });
                var revoke = workers.submit(() -> {
                    start.await(5, TimeUnit.SECONDS);
                    return administratorRequest("DELETE", firstGrant, null, second);
                });
                var disable = workers.submit(() -> {
                    start.await(5, TimeUnit.SECONDS);
                    return administratorRequest("PUT", users + "/" + operatorId + "/enabled",
                            Map.of("enabled", false), second);
                });
                var grantResult = grant.get(30, TimeUnit.SECONDS);
                if (grantResult.statusCode() == 200) {
                    assertTrue(List.of("success", "AUTH_ROLE_ACCOUNT_DISABLED")
                            .contains(json.readTree(grantResult.body()).get("code").asString()));
                } else {
                    assertEquals(403, grantResult.statusCode());
                }
                body(revoke.get(30, TimeUnit.SECONDS), 200, "success");
                body(disable.get(30, TimeUnit.SECONDS), 200, "success");
            }

            assertEquals(403, administratorRequest("PUT", secondGrant, null, first).statusCode());
            assertEquals(403, administratorRequest("PUT", users + "/" + operatorId + "/enabled",
                    Map.of("enabled", true), first).statusCode());
            body(administratorRequest("DELETE", firstGrant, null, second), 200, "success");
            assertEquals(1L, jdbc.queryForObject("""
                    select count(*) from auth_audit_event where event_type = 'ROLE_REVOKED' and target_id = ?
                    """, Long.class, firstId));
            body(administratorRequest("DELETE", operatorGrant, null, second), 200, "success");
            body(administratorRequest("DELETE", secondGrant, null, second), 200, "AUTH_LAST_ADMINISTRATOR");
            body(administratorRequest("GET", users + "/" + firstId, null, second), 200, "success");
            assertEquals(1L, jdbc.queryForObject("""
                    select count(*) from auth_user_role r join auth_user u on u.id = r.user_id
                    where r.role_id = ? and u.enabled
                    """, Long.class, protectedRole));
        } finally {
            jdbc.update("""
                    delete from auth_user_role where user_id in (select id from auth_user where username in (?, ?, ?))
                    """, firstName, secondName, operatorName);
            jdbc.update("delete from auth_role_permission where role_id = ?", operatorRole);
            jdbc.update("delete from auth_role where id = ?", operatorRole);
        }
    }

    @Test
    void managesSessionsAndKeepsLaterLoginsWhenRevocationIsRetried() throws Exception {
        String adminName = "session-admin-" + UUID.randomUUID();
        String memberName = "session-member-" + UUID.randomUUID();
        String temporary = UUID.randomUUID().toString();
        String password = UUID.randomUUID().toString();
        administratorProvisioning.provision(adminName, "会话管理员", temporary, 1440);
        try {
            String admin = completeAndLogin(adminName, temporary, password);
            String member = body(administratorRequest("POST", "/auth/admin/users",
                    Map.of("username", memberName, "displayName", "会话用户", "password", temporary), admin),
                    201, "success").get("id").asString();
            String other = completeAndLogin(memberName, temporary, password);
            var login = administratorRequest("POST", "/auth/login",
                    Map.of("username", memberName, "password", password), null);
            String selected = body(login, 200, "success").get("accessToken").asString();
            String selectedCookie = login.headers().firstValue("Set-Cookie").orElseThrow().split(";", 2)[0];
            String sessions = "/auth/admin/users/" + member + "/sessions";
            var page = Map.of("pageNo", 1, "pageSize", 10, "params", Map.of("status", "ACTIVE"));
            assertEquals(403, administratorRequest("POST", sessions + "/page", page, other).statusCode());
            var rows = body(administratorRequest("POST", sessions + "/page", page, admin), 200, "success");
            assertEquals(2, rows.get("total").asInt());
            String newest = rows.get("records").get(0).get("id").asString();
            var single = body(administratorRequest("POST", sessions + "/" + newest + "/revoke",
                    Map.of("reason", "结束指定会话"), admin), 200, "success");
            assertEquals(1, single.get("revokedCount").asInt());
            assertEquals(401, administratorRequest("GET", "/auth/me", null, selected).statusCode());
            body(administratorRequest("GET", "/auth/me", null, other), 200, "success");
            refreshCookie = selectedCookie;
            assertEquals(401, request("POST", "/auth/refresh", null, null).statusCode());
            refreshCookie = null;

            String commandId = UUID.randomUUID().toString();
            var command = Map.of("reason", "终止当前账号的全部会话", "commandId", commandId);
            var first = body(administratorRequest("POST", sessions + "/revoke-all", command, admin), 200, "success");
            assertEquals(1, first.get("revokedCount").asInt());
            assertEquals(401, administratorRequest("GET", "/auth/me", null, other).statusCode());
            String later = administratorToken(memberName, password);
            var recorded = body(administratorRequest("GET", sessions + "/revocations/" + commandId,
                    null, admin), 200, "success");
            var repeated = body(administratorRequest("POST", sessions + "/revoke-all", command, admin), 200, "success");
            assertEquals(recorded, repeated);
            assertEquals(first.get("revokedCount"), recorded.get("revokedCount"));
            body(administratorRequest("POST", sessions + "/revoke-all",
                    Map.of("reason", "另一个原因", "commandId", commandId), admin),
                    200, "AUTH_SESSION_COMMAND_CONFLICT");
            body(administratorRequest("GET", "/auth/me", null, later), 200, "success");
            assertEquals(1L, jdbc.queryForObject("""
                    select count(*) from auth_audit_event
                    where event_type = 'SESSIONS_REVOKED' and target_id = ? and details ->> 'commandId' = ?
                    """, Long.class, member, commandId));

            jdbc.execute("""
                    alter table auth_audit_event add constraint no_session_revoke_audit_fixture
                    check (event_type <> 'SESSIONS_REVOKED') not valid
                    """);
            try {
                String failedCommand = UUID.randomUUID().toString();
                assertEquals(500, administratorRequest("POST", sessions + "/revoke-all",
                        Map.of("reason", "验证审计失败回滚", "commandId", failedCommand), admin).statusCode());
                body(administratorRequest("GET", "/auth/me", null, later), 200, "success");
                body(administratorRequest("GET", sessions + "/revocations/" + failedCommand, null, admin),
                        200, "AUTH_SESSION_COMMAND_NOT_FOUND");
            } finally {
                jdbc.execute("alter table auth_audit_event drop constraint no_session_revoke_audit_fixture");
            }
            var existingLogin = administratorRequest("POST", "/auth/login",
                    Map.of("username", memberName, "password", password), null);
            String existingToken = body(existingLogin, 200, "success").get("accessToken").asString();
            String rotatingCookie = existingLogin.headers().firstValue("Set-Cookie").orElseThrow().split(";", 2)[0];
            var start = new CyclicBarrier(3);
            try (var workers = Executors.newFixedThreadPool(3)) {
                var loginRace = workers.submit(() -> {
                    start.await(5, TimeUnit.SECONDS);
                    return administratorRequest("POST", "/auth/login",
                            Map.of("username", memberName, "password", password), null);
                });
                var refreshRace = workers.submit(() -> {
                    start.await(5, TimeUnit.SECONDS);
                    var rotating = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/auth/refresh"))
                            .header("X-WMS-CSRF", "1").header("Cookie", rotatingCookie)
                            .POST(HttpRequest.BodyPublishers.noBody()).build();
                    return client.send(rotating, HttpResponse.BodyHandlers.ofString());
                });
                var revokeRace = workers.submit(() -> {
                    start.await(5, TimeUnit.SECONDS);
                    return administratorRequest("POST", sessions + "/revoke-all",
                            Map.of("reason", "验证并发边界", "commandId", UUID.randomUUID().toString()), admin);
                });
                var concurrent = body(loginRace.get(30, TimeUnit.SECONDS), 200, "success");
                var refreshed = refreshRace.get(30, TimeUnit.SECONDS);
                var revocation = body(revokeRace.get(30, TimeUnit.SECONDS), 200, "success");
                assertTrue(revocation.get("revokedCount").asInt() >= 2);
                assertEquals(401, administratorRequest("GET", "/auth/me", null, existingToken).statusCode());
                if (refreshed.statusCode() == 200) {
                    var rotated = body(refreshed, 200, "success").get("accessToken").asString();
                    assertEquals(401, administratorRequest("GET", "/auth/me", null, rotated).statusCode());
                } else {
                    assertEquals(401, refreshed.statusCode());
                }

                String concurrentToken = concurrent.get("accessToken").asString();
                String claim = concurrentToken.split("[.]")[1];
                var decoded = json.readTree(java.util.Base64.getUrlDecoder().decode(claim));
                var createdAt = jdbc.queryForObject("select created_at from auth_session where id = ?",
                        (row, index) -> row.getObject(1, OffsetDateTime.class), Long.valueOf(decoded.get("sid").asString()));
                var committedAt = OffsetDateTime.parse(revocation.get("recordedAt").asString());
                assertEquals(createdAt.isAfter(committedAt) ? 200 : 401,
                        administratorRequest("GET", "/auth/me", null, concurrentToken).statusCode());
            }
        } finally {
            jdbc.update("""
                    delete from auth_user_role where user_id in (select id from auth_user where username = ?)
                    """, adminName);
        }
    }

    @Test
    void versionsAccountProfilesAndRevokesOldSessionsOnOwnPasswordChange() throws Exception {
        var suffix = UUID.randomUUID().toString();
        String administratorName = "profile-admin-" + suffix;
        String username = "profile-member-" + suffix;
        String temporary = UUID.randomUUID().toString();
        String password = UUID.randomUUID().toString();
        String replacement = UUID.randomUUID().toString();
        administratorProvisioning.provision(administratorName, "用户管理员", temporary, 1440);
        long profileRole = -860104L;
        try {
            String admin = completeAndLogin(administratorName, temporary, password);
            String users = "/auth/admin/users";
            var invalidEmail = body(administratorRequest("POST", users, Map.of(
                    "username", username, "displayName", "具名用户", "password", temporary,
                    "email", "invalid-email"), admin), 200, "AUTH_INVALID_ACCOUNT_INPUT");
            assertEquals("email", invalidEmail.get("violations").get(0).get("field").asString());
            String userId = body(administratorRequest("POST", users, Map.of(
                    "username", username, "displayName", "具名用户", "password", temporary, "employeeNumber", suffix,
                    "email", "contact@example.invalid", "note", "管理员备注"), admin), 201, "success").get("id").asString();
            var list = body(administratorRequest("POST", users + "/page",
                    Map.of("pageNo", 1, "pageSize", 10, "params", Map.of("keyword", suffix, "mustChangePassword", true)),
                    admin), 200, "success");
            assertEquals(1, list.get("total").asInt());
            assertEquals(userId, list.get("records").get(0).get("id").asString());

            String member = completeAndLogin(username, temporary, password);
            String self = "/auth/me/account";
            var profile = body(administratorRequest("GET", self, null, member), 200, "success");
            assertFalse(profile.has("note"));
            assertEquals(suffix, profile.get("employeeNumber").asString());
            String version = profile.get("version").asString();
            var changed = body(administratorRequest("PATCH", self,
                    Map.of("version", version, "email", "revised@example.invalid"), member), 200, "success");
            assertEquals("revised@example.invalid", changed.get("email").asString());
            var savedByAdmin = Map.of("version", version, "displayName", "新显示名称",
                    "email", "stale@example.invalid", "employeeNumber", suffix, "note", "管理员备注");
            body(administratorRequest("PUT", users + "/" + userId + "/profile", savedByAdmin, admin),
                    200, "DATA_VERSION_CONFLICT");

            // 隔离样本只有资料维护权限，证明拆分后的重置及启停仍须单独授权。
            jdbc.update("""
                    insert into auth_role (id, code, name, scope, api_managed, created_by, updated_by)
                    values (?, 'PROFILE_ONLY_FIXTURE', '资料维护样本', 'GLOBAL', true, 'TEST', 'TEST')
                    """, profileRole);
            jdbc.update("""
                    insert into auth_role_permission (role_id, permission_id, scope)
                    select ?, id, scope from auth_permission where code = 'auth:user:manage'
                    """, profileRole);
            jdbc.update("insert into auth_user_role (user_id, role_id, granted_by) values (?, ?, 'TEST')",
                    Long.parseLong(userId), profileRole);
            body(administratorRequest("PATCH", users + "/" + userId, Map.of("displayName", "修改显示名称"), member),
                    200, "success");
            assertEquals(403, administratorRequest("POST", users + "/" + userId + "/password-reset",
                    Map.of("newPassword", replacement), member).statusCode());
            assertEquals(403, administratorRequest("PUT", users + "/" + userId + "/enabled",
                    Map.of("enabled", false), member).statusCode());

            String parallelSession = administratorToken(username, password);
            var incorrectPassword = body(administratorRequest("POST", self + "/password",
                    Map.of("currentPassword", "incorrect", "newPassword", replacement), member),
                    200, "AUTH_INCORRECT_CURRENT_PASSWORD");
            assertEquals("currentPassword", incorrectPassword.get("violations").get(0).get("field").asString());
            body(administratorRequest("GET", self, null, parallelSession), 200, "success");
            body(administratorRequest("POST", self + "/password",
                    Map.of("currentPassword", password, "newPassword", replacement), member), 200, "success");
            assertEquals(401, administratorRequest("GET", self, null, member).statusCode());
            assertEquals(401, administratorRequest("GET", self, null, parallelSession).statusCode());
            body(administratorRequest("GET", self, null, administratorToken(username, replacement)), 200, "success");
        } finally {
            jdbc.update("""
                    delete from auth_user_role where user_id in (select id from auth_user where username in (?, ?))
                    """, administratorName, username);
            jdbc.update("delete from auth_role_permission where role_id = ?", profileRole);
            jdbc.update("delete from auth_role where id = ?", profileRole);
        }
    }

    @Test
    void versionsEnterpriseProfileAndAuditsActualChanges() throws Exception {
        String name = "enterprise-admin-" + UUID.randomUUID();
        String temporary = UUID.randomUUID().toString();
        String password = UUID.randomUUID().toString();
        administratorProvisioning.provision(name, "企业管理员", temporary, 1440);
        try {
            String admin = completeAndLogin(name, temporary, password);
            String path = "/system/enterprise";
            assertEquals(401, administratorRequest("GET", path, null, null).statusCode());
            var before = body(administratorRequest("GET", path, null, admin), 200, "success");
            assertTrue(before.get("name").isNull());
            assertEquals("EverHaven WMS", before.get("displayName").asString());
            var input = Map.of("version", before.get("version").asString(), "name", "EverHaven 测试企业", "shortName", "EH");
            var after = body(administratorRequest("PUT", path, input, admin), 200, "success");
            assertEquals("EverHaven 测试企业", after.get("name").asString());
            assertEquals("EH", after.get("shortName").asString());
            body(administratorRequest("PUT", path, input, admin), 200, "DATA_VERSION_CONFLICT");
            assertEquals(1L, jdbc.queryForObject("""
                    select count(*) from auth_audit_event where event_type = 'ENTERPRISE_PROFILE_UPDATED'
                      and details -> 'after' ->> 'shortName' = 'EH'
                    """, Long.class));
        } finally {
            jdbc.update("""
                    delete from auth_user_role where user_id in (select id from auth_user where username = ?)
                    """, name);
        }
    }

    private String completeAndLogin(String username, String temporary, String password) throws Exception {
        body(administratorRequest("POST", "/auth/password/complete",
                Map.of("username", username, "temporaryPassword", temporary, "newPassword", password), null),
                200, "success");
        return administratorToken(username, password);
    }

    private String administratorToken(String username, String password) throws Exception {
        return body(administratorRequest("POST", "/auth/login",
                Map.of("username", username, "password", password), null), 200, "success").get("accessToken").asString();
    }

    private HttpResponse<String> administratorRequest(String method, String path, Object payload, String token)
            throws Exception {
        return request(method, path, payload, token, null, false);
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
            String username = "locale-admin-" + UUID.randomUUID();
            String temporary = UUID.randomUUID().toString();
            administratorProvisioning.provision(username, "语言管理员", temporary, 1440);
            accounts.completePasswordChange(username, temporary, UUID.randomUUID().toString());
            String actor = jdbc.queryForObject("select id from auth_user where username = ?", Long.class, username).toString();
            var all = localeManagement.list();
            var previous = all.stream().filter(row -> row.defaultLocale()).findFirst().orElseThrow();
            var next = all.stream().filter(row -> row.enabled() && !row.defaultLocale()).findFirst().orElseThrow();
            var saved = localeManagement.update(Long.parseLong(next.id()),
                    new UpdateLocale(next.displayName(), next.nativeName(), true, true, next.sortOrder(), next.version()),
                    actor);
            assertTrue(saved.defaultLocale());
            assertEquals(next.version() + 1, saved.version());
            var demoted = localeManagement.get(Long.parseLong(previous.id()));
            assertFalse(demoted.defaultLocale());
            assertEquals(previous.version() + 1, demoted.version());
            assertEquals(1L, jdbc.queryForObject("select count(*) from i18n_locale where is_default", Long.class));
            assertEquals(actor, jdbc.queryForObject("select updated_by from i18n_locale where id = ?",
                    String.class, Long.parseLong(previous.id())));
            assertEquals(next.localeCode(), jdbc.queryForObject("select locale from system_preference where user_id is null",
                    String.class));
            localeManagement.delete(Long.parseLong(previous.id()), demoted.version(), actor);
            assertTrue(jdbc.queryForObject("select deleted from i18n_locale where id = ?", Boolean.class,
                    Long.parseLong(previous.id())));
            status.setRollbackOnly();
        });
        assertEquals(1L, jdbc.queryForObject("select count(*) from i18n_locale where is_default and enabled and not deleted",
                Long.class));
    }

    private void verifyCatalogConcurrency(String token, String prefix) throws Exception {
        var caseRace = raceCatalogWrites(token, "/uom-category/save",
                Map.of("code", prefix + "-Kg", "name", "Mixed case"),
                Map.of("code", prefix + "-KG", "name", "Upper case"));
        assertEquals(1, caseRace.stream().filter(r -> "success".equals(r.path("code").asString())).count());
        var created = caseRace.stream().filter(r -> "success".equals(r.path("code").asString()))
                .findFirst().orElseThrow().get("data");
        String categoryId = created.get("id").asString();
        String code = created.get("code").asString();
        assertTrue(code.equals(prefix + "-Kg") || code.equals(prefix + "-KG"));
        assertEquals(code, jdbc.queryForObject("select code from uom_category where lower(code)=lower(?)",
                String.class, prefix + "-kg"));
        assertTrue(caseRace.stream().anyMatch(r ->
                List.of("UOM_CATEGORY_CODE_EXISTS", "DATA_DUPLICATE_KEY").contains(r.path("code").asString())));

        var baseA = Map.of("categoryId", categoryId, "code", code, "name", "同码基准候选 A",
                "defaultScale", 3, "referenceUnit", true, "refNum", "1", "refDen", "1");
        var baseB = Map.of("categoryId", categoryId, "code", code + "-b", "name", "基准候选 B",
                "defaultScale", 3, "referenceUnit", true, "refNum", "1", "refDen", "1");
        var baseRace = raceCatalogWrites(token, "/masterdata/units/save", baseA, baseB);
        assertEquals(1, baseRace.stream().filter(r -> "success".equals(r.path("code").asString())).count());
        assertEquals(1, baseRace.stream().filter(r -> "MD_DEPENDENCY".equals(r.path("code").asString())).count());
        var base = baseRace.stream().filter(r -> "success".equals(r.path("code").asString()))
                .findFirst().orElseThrow().get("data");
        assertEquals(1, jdbc.queryForObject("select count(*) from md_uom where category_id = ? and is_reference",
                Integer.class, Long.parseLong(categoryId)));
        String baseId = base.get("id").asString();
        String oneThird = body(request("POST", "/masterdata/units/save",
                Map.of("categoryId", categoryId, "code", prefix + "-third", "name", "三分之一",
                        "defaultScale", 0, "referenceUnit", false, "refNum", "1", "refDen", "3"), token),
                200, "success").get("id").asString();
        String convert = "/masterdata/units/preview-conversion";
        body(request("POST", convert, Map.of("sourceUnitId", oneThird, "targetUnitId", baseId, "quantity", "1"),
                token), 200, "MD_INEXACT");
        assertEquals("1", body(request("POST", convert, Map.of("sourceUnitId", oneThird, "targetUnitId", baseId,
                "quantity", "3"), token), 200, "success").get("targetQuantity").asString());

        var editA = Map.of("id", categoryId, "revision", 0, "code", code, "name", "版本竞争 A");
        var editB = Map.of("id", categoryId, "revision", 0, "code", code, "name", "版本竞争 B");
        var editRace = raceCatalogWrites(token, "/uom-category/save", editA, editB);
        assertEquals(1, editRace.stream().filter(r -> "success".equals(r.path("code").asString())).count());
        assertEquals(1, editRace.stream().filter(r -> "UOM_CATEGORY_STALE".equals(r.path("code").asString())).count());

        String miscCode = prefix + "-correction";
        String disposable = body(request("POST", "/uom-category/save", Map.of("code", miscCode, "name", "误建"), token),
                200, "success").get("id").asString();
        var deleted = body(request("POST", "/uom-category/" + disposable + "/actions/delete",
                Map.of("revision", 0, "reason", "误建删除", "requestId", UUID.randomUUID()), token), 200, "success");
        assertTrue(deleted.get("deleted").asBoolean());
        var records = body(request("POST", "/uom-category/" + disposable + "/history/page",
                Map.of("pageNo", 1, "pageSize", 10), token), 200, "success").get("records");
        assertEquals(disposable, records.get(0).get("before").get("id").asString());
        String recreated = body(request("POST", "/uom-category/save", Map.of("code", miscCode, "name", "重建"), token),
                200, "success").get("id").asString();
        assertNotEquals(disposable, recreated);
        var pcs = body(request("POST", "/masterdata/units/save",
                Map.of("categoryId", recreated, "code", miscCode, "name", "件", "defaultScale", 0,
                        "referenceUnit", true, "refNum", "1", "refDen", "1"), token), 200, "success");
        assertEquals(miscCode, pcs.get("code").asString());
        // 不同分类各持一把根锁，单位跨分类查重仍须由全局唯一索引兜底。
        String unitCode = prefix + "-unit";
        var unitCaseRace = raceCatalogWrites(token, "/masterdata/units/save",
                Map.of("categoryId", categoryId, "code", unitCode + "-Kg", "name", "单位候选 A",
                        "defaultScale", 3, "referenceUnit", false),
                Map.of("categoryId", recreated, "code", unitCode + "-KG", "name", "单位候选 B",
                        "defaultScale", 3, "referenceUnit", false));
        assertEquals(1, unitCaseRace.stream().filter(r -> "success".equals(r.path("code").asString())).count());
        assertTrue(unitCaseRace.stream().anyMatch(r ->
                List.of("MD_UNIT_CODE_EXISTS", "DATA_DUPLICATE_KEY").contains(r.path("code").asString())));
        var winningUnit = unitCaseRace.stream().filter(r -> "success".equals(r.path("code").asString()))
                .findFirst().orElseThrow().get("data");
        assertEquals(winningUnit.get("code").asString(), jdbc.queryForObject(
                "select code from md_uom where lower(code)=lower(?)", String.class, unitCode + "-kg"));
        assertEquals(Long.parseLong(winningUnit.get("id").asString()), jdbc.queryForObject(
                "select id from md_uom where lower(code)=lower(?)", Long.class, unitCode + "-KG"));

        String pcsId = pcs.get("id").asString();
        body(request("POST", convert, Map.of("sourceUnitId", pcsId, "targetUnitId", baseId, "quantity", "1"),
                token), 200, "MD_DIMENSION");
        String check = "/masterdata/units/preview-quantity";
        body(request("POST", check, Map.of("sourceUnitId", pcsId, "quantity", "1.1"), token), 200, "MD_SCALE_EXCEEDED");
        body(request("POST", check, Map.of("sourceUnitId", pcsId, "quantity", "1000000000000000000"),
                token), 200, "MD_QUANTITY_RANGE");
        body(request("POST", check, Map.of("sourceUnitId", baseId, "quantity", "0.125"), token), 200, "success");
    }

    private List<JsonNode> raceCatalogWrites(String token, String path, Object first, Object second) throws Exception {
        var barrier = new CyclicBarrier(2);
        try (var executor = Executors.newFixedThreadPool(2)) {
            var results = executor.invokeAll(List.<Callable<JsonNode>>of(
                    () -> concurrentCatalogWrite(token, path, first, barrier),
                    () -> concurrentCatalogWrite(token, path, second, barrier)), 15, TimeUnit.SECONDS);
            return List.of(results.get(0).get(), results.get(1).get());
        }
    }

    private JsonNode concurrentCatalogWrite(String token, String path, Object request, CyclicBarrier barrier)
            throws Exception {
        barrier.await(5, TimeUnit.SECONDS);
        var response = administratorRequest("POST", path, request, token);
        assertEquals(200, response.statusCode());
        return json.readTree(response.body());
    }

    private boolean catalogVisible(String token) throws Exception {
        return body(request("GET", "/auth/me/menus", null, token), 200, "success")
                .valueStream().anyMatch(menu -> "uom-categories".equals(menu.path("routeName").asString()));
    }

    private void setCatalogGrant(long role, String code, boolean enabled) {
        if (enabled) {
            jdbc.update("""
                    insert into auth_role_permission(role_id, permission_id, scope)
                    select ?, id, scope from auth_permission where code = ?
                    on conflict do nothing
                    """, role, code);
        } else {
            jdbc.update("""
                    delete from auth_role_permission p using auth_permission a
                    where p.role_id = ? and p.permission_id = a.id and a.code = ?
                    """, role, code);
        }
    }

    private void verifyUnitLifecycle(String token, String category, String kg, String g, String tonne) throws Exception {
        long role = -860120L;
        String catalog = "/uom-category/" + category;
        String unit = "/masterdata/units/";
        String convert = unit + "preview-conversion";
        String history = "/history/page";
        var page = Map.of("pageNo", 1, "pageSize", 30, "params", Map.of());
        var conversion = Map.of("sourceUnitId", g, "targetUnitId", kg, "quantity", "1000");
        var categoryData = body(request("GET", catalog, null, token), 200, "success");
        int revision = categoryData.get("revision").asInt();
        assertEquals(403, request("POST", catalog + "/actions/void",
                Map.of("revision", revision, "reason", "测试", "requestId", UUID.randomUUID()), token).statusCode());
        assertEquals(403, request("POST", catalog + history, page, token).statusCode());
        setCatalogGrant(role, "page:masterdata:units", true);
        assertTrue(catalogVisible(token));
        setCatalogGrant(role, "masterdata:uom-categories:read", false);
        assertTrue(catalogVisible(token));
        assertEquals(403, request("GET", catalog, null, token).statusCode());
        setCatalogGrant(role, "page:masterdata:units", false);
        assertFalse(catalogVisible(token));
        assertEquals(403, request("POST", "/uom-category/page", page, token).statusCode());
        setCatalogGrant(role, "masterdata:uom-categories:read", true);
        assertFalse(catalogVisible(token));
        body(request("GET", catalog, null, token), 200, "success");

        for (String permission : List.of("uom-categories:disable", "uom-categories:enable", "uom-categories:delete",
                "uom-categories:void", "uom-categories:history", "units:disable", "units:history")) {
            setCatalogGrant(role, "masterdata:" + permission, true);
        }
        body(request("DELETE", catalog, null, token), 200, "MD_UNIT_INVALID");
        body(request("POST", catalog + "/actions/void",
                Map.of("revision", revision, "reason", "测试", "requestId", UUID.randomUUID()), token), 200, "MD_DEPENDENCY");
        body(request("POST", unit + tonne + "/actions/disable",
                Map.of("revision", 0, "reason", "T 单独停用", "requestId", UUID.randomUUID()), token), 200, "success");
        var dependency = body(request("GET", catalog + "/dependencies?action=disable", null, token), 200, "success");
        assertFalse(dependency.get("warnings").isEmpty());
        String key = UUID.randomUUID().toString();
        var disable = Map.of("revision", revision, "reason", "暂停分类", "requestId", key);
        var disabled = body(request("POST", catalog + "/actions/disable", disable, token), 200, "success");
        String eventId = disabled.get("eventId").asString();
        assertEquals(eventId, body(request("POST", catalog + "/actions/disable", disable, token),
                200, "success").get("eventId").asString());
        body(request("POST", catalog + "/actions/disable",
                Map.of("revision", revision, "reason", "改了理由", "requestId", key), token), 200, "MD_COMMAND_CONFLICT");
        assertEquals(eventId, body(request("GET", "/uom-category/commands/" + key + "?operation=disable", null, token),
                200, "success").get("eventId").asString());
        body(request("POST", convert, conversion, token), 200, "MD_DEPENDENCY");
        for (String id : List.of(kg, g, tonne)) {
            var view = body(request("GET", unit + id, null, token), 200, "success");
            assertFalse(view.get("eligibleForNewUse").asBoolean());
            assertEquals(id.equals(tonne) ? "DISABLED" : "ENABLED", view.get("status").asString());
        }
        body(request("POST", catalog + "/actions/enable",
                Map.of("revision", revision, "reason", "旧版本", "requestId", UUID.randomUUID()), token),
                200, "UOM_CATEGORY_STALE");
        body(request("POST", catalog + "/actions/enable",
                Map.of("revision", revision + 1, "reason", "恢复分类", "requestId", UUID.randomUUID()), token), 200, "success");
        assertTrue(body(request("GET", unit + kg, null, token), 200, "success").get("eligibleForNewUse").asBoolean());
        assertTrue(body(request("GET", unit + g, null, token), 200, "success").get("eligibleForNewUse").asBoolean());
        assertFalse(body(request("GET", unit + tonne, null, token), 200, "success").get("eligibleForNewUse").asBoolean());
        var entries = body(request("POST", catalog + history, page, token), 200, "success").get("records");
        var event = entries.valueStream().filter(e -> eventId.equals(e.get("eventId").asString())).findFirst().orElseThrow();
        assertEquals("暂停分类", event.get("reason").asString());
        assertEquals("ENABLED", event.get("before").get("status").asString());
        assertEquals("DISABLED", event.get("after").get("status").asString());
        UUID.fromString(event.get("correlationId").asString());
        assertEquals(1L, entries.valueStream().filter(e -> key.equals(e.get("requestId").asString())
                && "success".equals(e.get("result").asString())).count());
        var unitEvents = body(request("POST", unit + tonne + history, page, token), 200, "success").get("records");
        assertEquals(1L, unitEvents.valueStream().filter(e -> "DISABLE".equals(e.get("action").asString())).count());

        long categoryId = Long.parseLong(category);
        jdbc.execute("alter table md_uom_change_event add constraint md_s1_fail_fixture check "
                + "(object_id <> " + categoryId + " or action <> 'DISABLE' or result <> 'success') not valid");
        try {
            body(request("POST", catalog + "/actions/disable",
                    Map.of("revision", revision + 2, "reason", "审计写失败", "requestId", UUID.randomUUID()), token),
                    500, "INTERNAL_SERVER_ERROR");
            var current = body(request("GET", catalog, null, token), 200, "success");
            assertEquals("ENABLED", current.get("status").asString());
            assertEquals(revision + 2, current.get("revision").asInt());
        } finally {
            jdbc.execute("alter table md_uom_change_event drop constraint md_s1_fail_fixture");
        }
        setCatalogGrant(role, "masterdata:units:read", false);
        assertEquals(403, request("POST", convert, conversion, token).statusCode());
        setCatalogGrant(role, "masterdata:units:read", true);
    }

    private void verifyUnitPreview(String token, String categoryId) throws Exception {
        String save = "/masterdata/units/save";
        String preview = "/masterdata/units/preview-conversion";
        String suffix = UUID.randomUUID().toString();
        assertEquals(401, request("POST", save, Map.of(), null).statusCode());
        var invalidUnit = new HashMap<String, Object>(Map.of("code", "BAD-" + suffix, "name", "无效比例",
                "categoryId", categoryId, "defaultScale", 3, "referenceUnit", false, "refNum", "1"));
        body(request("POST", save, Map.copyOf(invalidUnit), token), 200, "MD_UNIT_INVALID");
        invalidUnit.put("refDen", "0");
        body(request("POST", save, Map.copyOf(invalidUnit), token), 200, "MD_UNIT_INVALID");
        invalidUnit.put("refDen", "2");
        body(request("POST", save, Map.copyOf(invalidUnit), token), 200, "MD_CONVERSION_MISSING");
        assertEquals(0, jdbc.queryForObject("select count(*) from md_uom where code = ?",
                Integer.class, invalidUnit.get("code")));
        String kg = body(request("POST", save, Map.of("code", "KG-" + suffix, "name", "千克",
                "symbol", "kg", "categoryId", categoryId, "defaultScale", 3, "referenceUnit", true,
                "refNum", "1", "refDen", "1"), token), 200, "success").get("id").asString();
        String g = body(request("POST", save, Map.of("code", "G-" + suffix, "name", "克",
                "symbol", "g", "categoryId", categoryId, "defaultScale", 0, "referenceUnit", false,
                "refNum", "1", "refDen", "1000"), token), 200, "success").get("id").asString();
        invalidUnit.put("defaultScale", 1.9);
        assertEquals(400, request("POST", save, Map.copyOf(invalidUnit), token).statusCode());
        invalidUnit.put("defaultScale", "3");
        assertEquals(400, request("POST", save, Map.copyOf(invalidUnit), token).statusCode());
        invalidUnit.put("defaultScale", 3);
        invalidUnit.put("referenceUnitId", g);
        assertEquals(400, request("POST", save, Map.copyOf(invalidUnit), token).statusCode());
        assertEquals(0, jdbc.queryForObject("select count(*) from md_uom where code = ?",
                Integer.class, invalidUnit.get("code")));
        assertEquals("1", body(request("POST", preview, Map.of("sourceUnitId", g, "targetUnitId", kg,
                "quantity", "1000"), token), 200, "success").get("targetQuantity").asString());
        assertEquals("1000", body(request("POST", preview, Map.of("sourceUnitId", kg, "targetUnitId", g,
                "quantity", "1"), token), 200, "success").get("targetQuantity").asString());
        body(request("POST", preview, Map.of("sourceUnitId", kg, "targetUnitId", g,
                "quantity", "0.1251"), token), 200, "MD_SCALE_EXCEEDED");
        assertEquals(400, request("POST", preview, Map.of("sourceUnitId", kg, "targetUnitId", g,
                "quantity", 1.0), token).statusCode());
        String tonne = body(request("POST", save, Map.of("code", "T-" + suffix, "name", "吨",
                "categoryId", categoryId, "defaultScale", 0, "referenceUnit", false, "refNum", "1000", "refDen", "1"),
                token), 200, "success").get("id").asString();
        String box = body(request("POST", save, Map.of("code", "BOX-" + suffix, "name", "箱",
                "categoryId", categoryId, "defaultScale", 0, "referenceUnit", false),
                token), 200, "success").get("id").asString();
        assertEquals("1000000", body(request("POST", preview, Map.of("sourceUnitId", tonne, "targetUnitId", g,
                "quantity", "1"), token), 200, "success").get("targetQuantity").asString());
        body(request("POST", preview, Map.of("sourceUnitId", box, "targetUnitId", kg,
                "quantity", "1"), token), 200, "MD_CONVERSION_MISSING");
        assertEquals("999999999999999999.123", body(request("POST", "/masterdata/units/preview-quantity",
                Map.of("sourceUnitId", kg, "quantity", "999999999999999999.123"), token),
                200, "success").get("quantity").asString());
        body(request("POST", preview, Map.of("sourceUnitId", tonne, "targetUnitId", kg,
                "quantity", "1000000000000000"), token), 200, "MD_QUANTITY_RANGE");
        verifyUnitLifecycle(token, categoryId, kg, g, tonne);
        assertEquals(4, jdbc.queryForObject("select count(*) from md_uom where category_id = ?",
                Integer.class, Long.parseLong(categoryId)));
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
        assertEquals(403, administratorRequest("GET", "/auth/admin/menus", null, token).statusCode());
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
        verifyStandardNavigationContract(token);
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
        assertEquals(403, request("POST", "/uom-category/page", page, token).statusCode());
        assertEquals(403, request("POST", "/uom-category/save", Map.of("code", key, "name", "Unit"), token).statusCode());
        long catalogRole = -860120L;
        jdbc.update("""
                insert into auth_role (id, code, name, scope, api_managed, created_by, updated_by)
                values (?, 'MD_S1_HTTP_FIXTURE', '计量测试角色', 'GLOBAL', true, 'TEST', 'TEST')
                on conflict (id) do nothing
                """, catalogRole);
        jdbc.update("delete from auth_role_permission where role_id = ?", catalogRole);
        jdbc.update("""
                insert into auth_role_permission (role_id, permission_id, scope)
                select ?, id, scope from auth_permission where code in
                    ('masterdata:uom-categories:read', 'masterdata:uom-categories:write',
                     'masterdata:units:read', 'masterdata:units:write')
                on conflict do nothing
                """, catalogRole);
        jdbc.update("insert into auth_user_role(user_id,role_id,granted_by) values (?, ?, 'TEST')",
                Long.parseLong(accountId), catalogRole);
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
        assertEquals(403, request("DELETE", "/uom-category/" + saved.get("id").asString() + "?expectedRevision=0",
                null, token).statusCode());
        verifyUnitPreview(token, saved.get("id").asString());
        verifyCatalogConcurrency(token, key);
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
        String localePath = "/i18n/locales/" + created.get("id").asString();
        var enable = Map.of("expectedVersion", created.get("version").asString(), "displayName", "French",
                "nativeName", "Français", "enabled", true, "defaultLocale", false, "sortOrder", 0);
        body(request("PUT", localePath, enable, token), 200, "LOCALE_CRITICAL_MESSAGES_MISSING");
        // 为实际启用路径准备必要文案。仍保留单条格式异常文案验证运行时回退。
        jdbc.update("""
                insert into i18n_translation (id, message_id, locale_id, message_text)
                select -800000 - m.id, m.id, target.id, standard.message_text
                from i18n_message m join i18n_translation standard on standard.message_id = m.id
                join i18n_locale source on source.id = standard.locale_id
                cross join i18n_locale target
                where source.locale_code = ? and target.locale_code = ? and m.message_key in (
                  'navigation.signin', 'auth.login.welcome', 'auth.username', 'auth.password',
                  'auth.temporarypassword', 'auth.newpassword', 'auth.changepassword', 'auth.signout', 'common.cancel',
                  'system.auth.account.last_administrator', 'system.auth.account.incorrect_password')
                """, base, newLocale);
        String template = "/i18n/messages/system.locales.deleteconfirm";
        var templateBefore = body(administratorRequest("GET", template, null, token), 200, "success");
        String target = template + "/translations/" + newLocale;
        body(administratorRequest("PUT", target,
                Map.of("expectedVersion", templateBefore.get("version").asString(), "messageText", "Supprimer la langue ?"),
                token), 200, "I18N_STANDARD_TRANSLATION_PLACEHOLDERS");
        var valid = body(administratorRequest("PUT", target, Map.of(
                "expectedVersion", templateBefore.get("version").asString(), "messageText", "Supprimer la langue {0} ?"),
                token), 200, "success");
        String english = template + "/translations/en-US";
        var edited = body(administratorRequest("PUT", english,
                Map.of("expectedVersion", valid.get("version").asString(), "messageText", "Remove language {0}?"),
                token), 200, "success");
        String translatorName = "translator-" + UUID.randomUUID();
        String translatorPassword = UUID.randomUUID().toString();
        String translatorTemporary = UUID.randomUUID().toString();
        String translatorId = body(administratorRequest("POST", "/auth/admin/users", Map.of(
                "username", translatorName, "displayName", "翻译员", "password", translatorTemporary), token),
                201, "success").get("id").asString();
        String translationRole = body(administratorRequest("POST", "/auth/admin/roles",
                Map.of("code", "TRANSLATOR_" + UUID.randomUUID().toString().replace("-", ""), "name", "翻译",
                        "permissionCodes", List.of("i18n:translation:write", "i18n:locale:write")), token), 201, "success").get("id").asString();
        body(administratorRequest("PUT", "/auth/admin/users/" + translatorId + "/roles/" + translationRole, null, token),
                200, "success");
        String translator = completeAndLogin(translatorName, translatorTemporary, translatorPassword);
        assertEquals(403, administratorRequest("POST", "/i18n/messages",
                Map.of("messageKey", "system.unreleased"), translator).statusCode());
        assertEquals(403, administratorRequest("PUT", template,
                Map.of("expectedVersion", edited.get("version").asString(), "enabled", false), translator).statusCode());
        var restored = body(administratorRequest("POST", english + "/restore-standard",
                Map.of("expectedVersion", edited.get("version").asString()), translator), 200, "success");
        assertTrue(restored.get("translations").valueStream().anyMatch(translation ->
                translation.get("localeCode").asString().equals("en-US")
                        && translation.get("messageText").asString().equals("Delete locale {0}?")));
        var switchDefault = new java.util.HashMap<>(enable);
        switchDefault.put("defaultLocale", true);
        assertEquals(403, administratorRequest("PUT", localePath, switchDefault, translator).statusCode());
        jdbc.execute("""
                alter table auth_audit_event add constraint no_translation_audit_fixture
                check (event_type <> 'I18N_TRANSLATION_SAVED') not valid
                """);
        try {
            assertEquals(500, administratorRequest("PUT", english, Map.of(
                    "expectedVersion", restored.get("version").asString(), "messageText", "Rollback test {0}"),
                    translator).statusCode());
            assertEquals(restored, body(administratorRequest("GET", template, null, token), 200, "success"));
        } finally {
            jdbc.execute("alter table auth_audit_event drop constraint no_translation_audit_fixture");
        }
        var enabled = body(request("PUT", localePath, enable, token), 200, "success");
        String path = "/i18n/runtime/bundle?locale=" + newLocale;
        var active = body(request("GET", path, null, token), 200, "success");
        assertEquals(newLocale, active.get("requestedLocale").asString());
        assertEquals(newLocale, active.get("effectiveLocale").asString());
        assertEquals(text, active.get("messages").get(key).asString());
        String preferences = "/system/preferences/me";
        var previousPreference = body(request("GET", preferences, null, token), 200, "success");
        var selectedPreference = body(request("PATCH", preferences, Map.of(
                "expectedVersion", previousPreference.get("version").asString(),
                "values", Map.of("locale", newLocale)), token), 200, "success");
        var disabled = body(request("PUT", localePath, Map.of(
                "expectedVersion", enabled.get("version").asString(), "displayName", "French",
                "nativeName", "Français", "enabled", false, "defaultLocale", false, "sortOrder", 0),
                token), 200, "success");
        var preferenceWithFallback = body(request("GET", preferences, null, token), 200, "success");
        assertEquals(newLocale, preferenceWithFallback.get("overrides").get("locale").asString());
        assertEquals(base, preferenceWithFallback.get("effective").get("locale").asString());
        var fallback = body(request("GET", path, null, token), 200, "success");
        assertEquals(newLocale, fallback.get("requestedLocale").asString());
        assertEquals(base, fallback.get("effectiveLocale").asString());
        assertEquals(text, fallback.get("messages").get(key).asString());
        body(request("PUT", localePath, Map.of(
                "expectedVersion", disabled.get("version").asString(), "displayName", "French",
                "nativeName", "Français", "enabled", true, "defaultLocale", false, "sortOrder", 0), token),
                200, "success");
        var preferenceAfterReactivation = body(request("GET", preferences, null, token), 200, "success");
        assertEquals(selectedPreference.get("version"), preferenceAfterReactivation.get("version"));
        assertEquals(newLocale, preferenceAfterReactivation.get("effective").get("locale").asString());
        body(request("PATCH", preferences, Map.of(
                "expectedVersion", preferenceAfterReactivation.get("version").asString(), "inherit", List.of("locale")),
                token), 200, "success");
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

    private void verifyStandardNavigationContract(String token) throws Exception {
        var me = body(request("GET", "/auth/me", null, token), 200, "success");
        assertFalse(me.get("permissions").valueStream().anyMatch(p -> p.asString().equals("system:menu:manage")));
        long historyCount = jdbc.queryForObject("select count(*) from system_menu", Long.class);
        long historicalGrantCount = jdbc.queryForObject("""
                select count(*) from auth_role_permission link join auth_permission authority
                on authority.id = link.permission_id where authority.code = 'system:menu:manage'
                """, Long.class);
        assertTrue(historyCount > 0);
        assertTrue(historicalGrantCount > 0);
        assertEquals(403, administratorRequest("GET", "/auth/admin/menus", null, token).statusCode());
        assertEquals(403, administratorRequest("POST", "/auth/admin/menus", Map.of(), token).statusCode());
        assertEquals(403, administratorRequest("PUT", "/auth/admin/menus/-105", Map.of("version", 0), token).statusCode());
        assertEquals(401, administratorRequest("GET", "/auth/admin/menus", null, null).statusCode());
        var navigation = body(request("GET", "/auth/me/menus", null, token), 200, "success");
        var routes = navigation.valueStream().map(item -> item.path("routeName").asString("")).toList();
        assertTrue(routes.containsAll(List.of("users", "roles", "sessions", "audit", "enterprise")));
        assertFalse(routes.contains("uom-categories"));
        assertFalse(routes.contains("menus"));
        assertEquals(historyCount, jdbc.queryForObject("select count(*) from system_menu", Long.class));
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
        return request(method, path, payload, token, etag, true);
    }

    private HttpResponse<String> request(String method, String path, Object payload, String token, String etag,
                                         boolean capture) throws Exception {
        var builder = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + path));
        boolean cookieRoute = List.of("/auth/login", "/auth/refresh", "/auth/logout").contains(path);
        if (cookieRoute) {
            builder.header("X-WMS-CSRF", "1");
            if (capture && refreshCookie != null) builder.header("Cookie", refreshCookie);
        }
        if (etag != null) builder.header("If-None-Match", etag);
        if (token != null) builder.header("Authorization", "Bearer " + token);
        if (payload != null) builder.header("Content-Type", "application/json");
        var body = payload == null ? HttpRequest.BodyPublishers.noBody()
                : HttpRequest.BodyPublishers.ofString(json.writeValueAsString(payload));
        var response = client.send(builder.method(method, body).build(), HttpResponse.BodyHandlers.ofString());
        UUID.fromString(response.headers().firstValue(RequestCorrelation.HEADER).orElseThrow());
        if (!capture) return response;
        if (cookieRoute) response.headers().firstValue("Set-Cookie").ifPresent(cookie -> {
            refreshCookie = cookie.substring(0, cookie.indexOf(';'));
            if (refreshCookie.equals("WMS_REFRESH=")) refreshCookie = null;
        });
        if (path.startsWith("/system/preferences/") || path.startsWith("/i18n/") || path.startsWith("/uom-category/") ||
                path.startsWith("/masterdata/units/") || path.startsWith("/auth/admin/users/") ||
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
