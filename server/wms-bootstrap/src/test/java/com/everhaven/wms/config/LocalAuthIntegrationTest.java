package com.everhaven.wms.config;

import com.everhaven.i18n.resolver.I18nMessageResolver;
import com.everhaven.i18n.runtime.I18nLocalePolicy;
import com.everhaven.i18n.transaction.I18nUnitOfWork;
import com.everhaven.wms.audit.JpaAuditConfig;
import com.everhaven.wms.common.error.WmsException;
import com.everhaven.wms.system.auth.entity.AuthRoleEntity;
import com.everhaven.wms.system.auth.repository.AuthGlobalPermissionRepository;
import com.everhaven.wms.system.auth.repository.AuthRoleRepository;
import com.everhaven.wms.system.auth.service.AuthAccountService;
import com.everhaven.wms.system.auth.service.AuthAdministratorProvisioning;
import com.everhaven.wms.system.auth.service.AuthRoleService;
import com.everhaven.wms.system.auth.service.AuthSessionCleanup;
import com.everhaven.wms.system.i18n.controller.LocaleManagementController;
import com.everhaven.wms.system.i18n.dto.LocaleManagementRequests.CreateLocale;
import com.everhaven.wms.system.i18n.service.LocaleManagementService;
import com.everhaven.wms.web.RequestCorrelationFilter;
import com.jayway.jsonpath.JsonPath;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.extension.ExtendWith;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.persistence.autoconfigure.EntityScan;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.Pbkdf2PasswordEncoder;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 通过实际 Spring Security 过滤链、JPA 和隔离 PostgreSQL 验证本地登录及会话失效。
 */
@SpringBootTest(classes = LocalAuthIntegrationTest.AuthTestApplication.class, properties = {
        "spring.jpa.hibernate.ddl-auto=validate",
        "spring.jpa.open-in-view=false",
        "wms.id.worker-id=0",
        "wms.id.data-center-id=0",
        "wms.auth.access-token-minutes=5",
        "wms.auth.session-hours=6",
        "wms.auth.login-source-max=3",
        // 仅在集成测试中开启请求摘要，验证 DEBUG 日志与响应、审计的关联。
        "logging.level.com.everhaven.wms.http.access=DEBUG"
})
@AutoConfigureMockMvc
@EnabledIfEnvironmentVariable(named = "WMS_AUTH_TEST_JDBC_URL", matches = "jdbc:postgresql:.*")
class LocalAuthIntegrationTest {

    @BeforeAll
    static void disableSeededAdministrator(@Autowired JdbcTemplate jdbc) {
        // 恢复场景需要没有预置管理员可用，隔离库中只暂时停用这条种子账号。
        jdbc.update("update auth_user set enabled = false where username = 'admin'");
    }

    @AfterAll
    static void restoreSeededAdministrator(@Autowired JdbcTemplate jdbc) {
        jdbc.update("update auth_user set enabled = true where username = 'admin'");
    }

    private static final long USER_ID = 860001L;
    private static final String USERNAME = "auth-test-operator";
    private static final String PASSWORD = "local-auth-test-fixture-only";
    private static final String LOCALES = "/i18n/locales";
    private static final String COOKIE = "WMS_REFRESH";
    private static final String LOGIN = "/auth/login";
    private static final String ADMIN_USERS = "/auth/admin/users";
    private static final String LOGIN_HISTORY = "/auth/admin/login-history/page";
    private static final String ADMIN_ROLES = "/auth/admin/roles";
    private static final String ADMIN_PERMISSIONS = "/auth/admin/permissions";
    private int nextSource;

    @Autowired
    private MockMvc mvc;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private AuthAccountService accounts;

    @Autowired
    private AuthAdministratorProvisioning administrators;

    @Autowired
    private AuthSessionCleanup sessionCleanup;

    @Autowired
    private AuthRoleRepository roles;

    @Autowired
    private AuthRoleService roleManagement;

    @Autowired
    private AuthGlobalPermissionRepository globalPermissions;

    @Autowired
    private JwtDecoder jwtDecoder;

    @Autowired
    private JwtEncoder jwtEncoder;

    @Autowired
    private PlatformTransactionManager transactions;

    @MockitoBean
    private LocaleManagementService localeManagementService;

    @MockitoBean
    private com.everhaven.wms.system.i18n.service.DirectoryPageService directoryPages;

    @MockitoBean
    private I18nMessageResolver messageResolver;

    @MockitoBean
    private I18nUnitOfWork i18nUnitOfWork;

    @MockitoBean
    private I18nLocalePolicy localePolicy;

    @DynamicPropertySource
    static void configure(DynamicPropertyRegistry properties) {
        properties.add("spring.datasource.url", () -> System.getenv("WMS_AUTH_TEST_JDBC_URL"));
        properties.add("spring.datasource.username", () -> System.getenv("WMS_AUTH_TEST_JDBC_USER"));
        properties.add("spring.datasource.password", () -> System.getenv("WMS_AUTH_TEST_JDBC_PASSWORD"));
        properties.add("WMS_JWT_SECRET", () -> Base64.getEncoder().encodeToString(new byte[32]));
    }

    @BeforeEach
    void createAccount() {
        nextSource = 100;
        jdbc.execute("delete from auth_login_limit");
        jdbc.update("delete from auth_refresh_credential where session_id in (select id from auth_session where user_id = ?)", USER_ID);
        when(messageResolver.resolve(anyString(), any(Locale.class)))
                .thenAnswer(invocation -> invocation.getArgument(0, String.class));
        jdbc.update("delete from auth_user_role where user_id = ?", USER_ID);
        jdbc.update("delete from auth_session where user_id = ?", USER_ID);
        jdbc.update("delete from auth_user_credential where user_id = ?", USER_ID);
        jdbc.update("delete from auth_user where id = ?", USER_ID);
        jdbc.update("""
                insert into auth_user (id, username, display_name, created_by, updated_by)
                values (?, ?, '测试账号', 'SYSTEM', 'SYSTEM')
                """, USER_ID, USERNAME);
        var encoder = new Pbkdf2PasswordEncoder("", 16, 600000,
                Pbkdf2PasswordEncoder.SecretKeyFactoryAlgorithm.PBKDF2WithHmacSHA256);
        jdbc.update("insert into auth_user_credential (user_id, password_hash) values (?, ?)",
                USER_ID, "{pbkdf2-wms-v1}" + encoder.encode(PASSWORD));
    }

    @AfterEach
    void removeFixtureGrants() {
        jdbc.update("delete from auth_user_role where user_id = ?", USER_ID);
    }

    @Test
    void logsInWithDatabaseCredentialAndRevokesCurrentSessionOnLogout() throws Exception {
        mvc.perform(get(LOCALES)).andExpect(status().isUnauthorized());

        var first = loginResponse(USERNAME, PASSWORD);
        String firstToken = bearer(first);
        String secondToken = login();
        mvc.perform(get(LOCALES).header(HttpHeaders.AUTHORIZATION, firstToken))
                .andExpect(status().isOk());

        var jwt = jwtDecoder.decode(firstToken.substring(7));
        var expired = JwtClaimsSet.builder().claims(claims -> claims.putAll(jwt.getClaims()))
                .issuedAt(Instant.now().minusSeconds(600)).expiresAt(Instant.now().minusSeconds(300)).build();
        String expiredBearer = "Bearer " + jwtEncoder.encode(JwtEncoderParameters.from(
                JwsHeader.with(MacAlgorithm.HS256).build(), expired)).getTokenValue();
        mvc.perform(get("/auth/me").header(HttpHeaders.AUTHORIZATION, expiredBearer)).andExpect(status().isUnauthorized());
        mvc.perform(sessionPost("/auth/logout").header(HttpHeaders.AUTHORIZATION, expiredBearer).cookie(first.getCookie(COOKIE)))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("Max-Age=0")));
        mvc.perform(sessionPost("/auth/refresh").cookie(first.getCookie(COOKIE))).andExpect(status().isUnauthorized());
        assertEquals(1L, jdbc.queryForObject("""
                select count(*) from auth_session where user_id = ? and revoke_reason = 'LOGOUT'
                """, Long.class, USER_ID));

        mvc.perform(get(LOCALES).header(HttpHeaders.AUTHORIZATION, firstToken))
                .andExpect(status().isUnauthorized());
        mvc.perform(get(LOCALES).header(HttpHeaders.AUTHORIZATION, secondToken))
                .andExpect(status().isOk());
    }

    @Test
    void rejectsWrongPasswordAndDisabledAccountWithoutIssuingSession() throws Exception {
        mvc.perform(sessionPost(LOGIN).contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody(USERNAME, "wrong-password")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_INVALID_CREDENTIALS"));

        jdbc.update("update auth_user set enabled = false where id = ?", USER_ID);
        mvc.perform(sessionPost(LOGIN).contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody(USERNAME, PASSWORD)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_INVALID_CREDENTIALS"));
        assertEquals(0L, jdbc.queryForObject(
                "select count(*) from auth_session where user_id = ?", Long.class, USER_ID));
    }

    @Test
    void rejectsExistingAccessTokenWhenAccountIsDisabled() throws Exception {
        String token = login();
        jdbc.update("update auth_user set enabled = false where id = ?", USER_ID);
        mvc.perform(get(LOCALES).header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void rejectsOrphanSessionWhenAccountNoLongerExists() throws Exception {
        String token = login();
        jdbc.update("delete from auth_user where id = ?", USER_ID);
        assertEquals(1L, jdbc.queryForObject(
                "select count(*) from auth_session where user_id = ?", Long.class, USER_ID));

        mvc.perform(get(LOCALES).header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void requiresPasswordChangeBeforeIssuingBusinessToken() throws Exception {
        jdbc.update("update auth_user_credential set must_change_password = true where user_id = ?", USER_ID);
        mvc.perform(sessionPost(LOGIN).contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody(USERNAME, PASSWORD)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_INVALID_CREDENTIALS"));
        assertEquals(0L, jdbc.queryForObject(
                "select count(*) from auth_session where user_id = ?", Long.class, USER_ID));
    }

    @Test
    void accountOperationsManageCredentialAndRevokeSessions() throws Exception {
        String username = "managed-" + UUID.randomUUID();
        var created = accounts.create(username, "原显示名", PASSWORD, "SYSTEM");
        Long id = Long.valueOf(created.id());

        assertEquals(1L, jdbc.queryForObject(
                "select count(*) from auth_user_credential where user_id = ?", Long.class, id));
        accounts.updateDisplayName(id, "新显示名", "admin-42");
        var updated = accounts.get(id);
        assertEquals("新显示名", updated.displayName());
        assertEquals("admin-42", updated.updatedBy());

        String firstToken = login(username, PASSWORD);
        String newPassword = "a-new-password-for-verification";
        accounts.resetPassword(id, newPassword, false, "admin-42");
        mvc.perform(get(LOCALES).header(HttpHeaders.AUTHORIZATION, firstToken))
                .andExpect(status().isUnauthorized());
        mvc.perform(sessionPost(LOGIN).contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody(username, PASSWORD)))
                .andExpect(status().isUnauthorized());

        String secondToken = login(username, newPassword);
        accounts.setEnabled(id, false, "admin-42");
        accounts.setEnabled(id, true, "admin-42");
        mvc.perform(get(LOCALES).header(HttpHeaders.AUTHORIZATION, secondToken))
                .andExpect(status().isUnauthorized());
        assertEquals(2L, jdbc.queryForObject("""
                select count(*) from auth_session
                where user_id = ? and revoke_reason in ('PASSWORD_RESET', 'ACCOUNT_DISABLED')
                """, Long.class, id));
        login(username, newPassword);
    }

    @Test
    void passwordResetCanProvisionMissingLocalCredentialForExistingAccount() throws Exception {
        jdbc.update("delete from auth_user_credential where user_id = ?", USER_ID);
        accounts.resetPassword(USER_ID, PASSWORD, false, "admin-42");
        login();
    }

    @Test
    void rejectsAnonymousAndUnprivilegedRequestsToAccountAdministration() throws Exception {
        mvc.perform(get(ADMIN_USERS + "/" + USER_ID))
                .andExpect(status().isUnauthorized());

        String token = login();
        mvc.perform(get(ADMIN_USERS + "/" + USER_ID).header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isForbidden());
        mvc.perform(put(ADMIN_USERS + "/" + USER_ID + "/enabled")
                        .header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"enabled\":false}"))
                .andExpect(status().isForbidden());
        assertEquals(true, jdbc.queryForObject(
                "select enabled from auth_user where id = ?", Boolean.class, USER_ID));
    }

    @Test
    void readOnlyAdminCanPageWithoutFiltersAndCannotCreateAccounts() throws Exception {
        jdbc.update("""
                insert into auth_role (id, code, name, scope, created_by, updated_by)
                values (860091, 'TEST_ACCOUNT_READER', '账号查看员', 'GLOBAL', 'SYSTEM', 'SYSTEM')
                on conflict (id) do nothing
                """);
        jdbc.update("""
                insert into auth_role_permission (role_id, permission_id, scope)
                select 860091, id, 'GLOBAL' from auth_permission where code = 'auth:user:read'
                on conflict do nothing
                """);
        jdbc.update("""
                insert into auth_user_role (user_id, role_id, granted_by)
                values (?, 860091, 'SYSTEM')
                """, USER_ID);
        String token = login();

        mvc.perform(post(ADMIN_USERS + "/page").header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pageNo\":1,\"pageSize\":1}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.pageSize").value(1))
                .andExpect(jsonPath("$.data.records[0].id").isString());
        mvc.perform(post(ADMIN_USERS).header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"forbidden-created","displayName":"新员工","password":"%s"}
                                """.formatted(PASSWORD)))
                .andExpect(status().isForbidden());
        assertEquals(0L, jdbc.queryForObject(
                "select count(*) from auth_user where username = 'forbidden-created'", Long.class));
    }

    @Test
    void adminManagesAccountsAndLosesAccessWhenGlobalRoleIsRevoked() throws Exception {
        String token = login();
        jdbc.update("""
                insert into auth_user_role (user_id, role_id, granted_by)
                select ?, id, 'SYSTEM' from auth_role where code = 'SYSTEM_ADMIN'
                """, USER_ID);

        String username = "admin-created-" + UUID.randomUUID();
        var result = mvc.perform(post(ADMIN_USERS).header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"%s","displayName":"新员工","password":"%s"}
                                """.formatted(username, PASSWORD)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.username").value(username))
                .andExpect(jsonPath("$.data.passwordHash").doesNotExist())
                .andReturn();
        String id = JsonPath.read(result.getResponse().getContentAsString(), "$.data.id");

        mvc.perform(post(ADMIN_USERS + "/page").header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"pageNo":1,"pageSize":10,"params":{"username":"%s","enabled":true}}
                                """.formatted(username)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(1))
                .andExpect(jsonPath("$.data.records[0].id").value(id));

        mvc.perform(get(ADMIN_USERS + "/" + id).header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.createdBy").value(Long.toString(USER_ID)));

        mvc.perform(patch(ADMIN_USERS + "/" + id).header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"displayName\":\"仓管员\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.displayName").value("仓管员"));

        mvc.perform(sessionPost(LOGIN).contentType(MediaType.APPLICATION_JSON).content(loginBody(username, PASSWORD)))
                .andExpect(status().isUnauthorized());
        String employeeToken = loginAfterCompletingPassword(username);
        mvc.perform(post(ADMIN_USERS + "/" + id + "/password-reset").header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"newPassword\":\"replacement-password-for-local-test\"}"))
                .andExpect(status().isOk());
        mvc.perform(get(LOCALES).header(HttpHeaders.AUTHORIZATION, employeeToken))
                .andExpect(status().isUnauthorized());

        mvc.perform(put(ADMIN_USERS + "/" + id + "/enabled").header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"enabled\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.enabled").value(false));
        assertEquals(4L, jdbc.queryForObject("""
                select count(*) from auth_audit_event
                where actor_subject = ? and target_type = 'USER' and target_id = ? and outcome = 'SUCCESS'
                """, Long.class, Long.toString(USER_ID), id));

        jdbc.update("delete from auth_user_role where user_id = ?", USER_ID);
        mvc.perform(get(ADMIN_USERS + "/" + id).header(HttpHeaders.AUTHORIZATION, token))
                .andExpect(status().isForbidden());
    }

    @Test
    void dynamicRoleGrantsAndRevokesWithoutReplacingJwt() throws Exception {
        String administrator = roleAdministrator();
        String username = "dynamic-role-user-" + UUID.randomUUID();
        String userId = accounts.create(username, "岗位测试", PASSWORD, "SYSTEM").id();
        String employee = login(username, PASSWORD);

        mvc.perform(get(ADMIN_USERS + "/" + userId).header(HttpHeaders.AUTHORIZATION, employee))
                .andExpect(status().isForbidden());
        mvc.perform(post(ADMIN_ROLES).header(HttpHeaders.AUTHORIZATION, employee)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(roleBody("ORDINARY_CREATE", "auth:user:read")))
                .andExpect(status().isForbidden());
        mvc.perform(get(ADMIN_PERMISSIONS).header(HttpHeaders.AUTHORIZATION, administrator))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.code == 'auth:user:read')]").isNotEmpty());

        String roleCode = "DYNAMIC_" + UUID.randomUUID().toString().replace("-", "").toUpperCase(Locale.ROOT);
        var result = mvc.perform(post(ADMIN_ROLES).header(HttpHeaders.AUTHORIZATION, administrator)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(roleBody(roleCode, "auth:user:read")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.code").value(roleCode))
                .andExpect(jsonPath("$.data.apiManaged").value(true))
                .andReturn();
        String roleId = JsonPath.read(result.getResponse().getContentAsString(), "$.data.id");
        mvc.perform(get(ADMIN_ROLES).header(HttpHeaders.AUTHORIZATION, administrator))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.code == '" + roleCode + "')]").isNotEmpty());

        String assignment = ADMIN_USERS + "/" + userId + "/roles/" + roleId;
        jdbc.update("update auth_role set api_managed = false where id = ?", Long.valueOf(roleId));
        mvc.perform(put(assignment).header(HttpHeaders.AUTHORIZATION, administrator))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("AUTH_ROLE_NOT_API_MANAGED"));
        jdbc.update("update auth_role set api_managed = true where id = ?", Long.valueOf(roleId));
        // 两个真实请求同时授权：唯一关系及一次安全审计必须保持幂等。
        var barrier = new CyclicBarrier(2);
        try (var executor = Executors.newFixedThreadPool(2)) {
            Callable<Void> grant = () -> {
                barrier.await(10, TimeUnit.SECONDS);
                mvc.perform(put(assignment).header(HttpHeaders.AUTHORIZATION, administrator))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.code").value("success"));
                return null;
            };
            var first = executor.submit(grant);
            var second = executor.submit(grant);
            first.get(30, TimeUnit.SECONDS);
            second.get(30, TimeUnit.SECONDS);
        }
        assertEquals(1L, jdbc.queryForObject("""
                select count(*) from auth_user_role where user_id = ? and role_id = ?
                """, Long.class, Long.valueOf(userId), Long.valueOf(roleId)));
        var grantedAt = jdbc.queryForObject("""
                select granted_at from auth_user_role where user_id = ? and role_id = ?
                """, OffsetDateTime.class, Long.valueOf(userId), Long.valueOf(roleId));
        mvc.perform(put(assignment).header(HttpHeaders.AUTHORIZATION, administrator))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("success"));
        assertEquals(grantedAt, jdbc.queryForObject("""
                select granted_at from auth_user_role where user_id = ? and role_id = ?
                """, OffsetDateTime.class, Long.valueOf(userId), Long.valueOf(roleId)));
        mvc.perform(get(ADMIN_USERS + "/" + userId + "/roles").header(HttpHeaders.AUTHORIZATION, administrator))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].id").value(roleId));
        mvc.perform(get(ADMIN_USERS + "/" + userId).header(HttpHeaders.AUTHORIZATION, employee))
                .andExpect(status().isOk());
        mvc.perform(post(ADMIN_USERS).header(HttpHeaders.AUTHORIZATION, employee)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"forbidden-rbac-create","displayName":"禁止","password":"%s"}
                                """.formatted(PASSWORD)))
                .andExpect(status().isForbidden());

        for (int i = 0; i < 2; i++) {
            mvc.perform(delete(assignment).header(HttpHeaders.AUTHORIZATION, administrator))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value("success"));
        }
        mvc.perform(get(ADMIN_USERS + "/" + userId).header(HttpHeaders.AUTHORIZATION, employee))
                .andExpect(status().isForbidden());
        assertEquals(0L, jdbc.queryForObject("""
                select count(*) from auth_user_role where user_id = ? and role_id = ?
                """, Long.class, Long.valueOf(userId), Long.valueOf(roleId)));
        assertEquals(2L, jdbc.queryForObject("""
                select count(*) from auth_audit_event where target_id = ? and target_type = 'USER'
                  and details ->> 'roleId' = ? and event_type in ('ROLE_GRANTED', 'ROLE_REVOKED')
                """, Long.class, userId, roleId));
    }

    @Test
    void apiRejectsOperationsManagedByDeploymentAndRollsBackNonAssignableRole() throws Exception {
        String administrator = roleAdministrator();
        Long protectedRole = jdbc.queryForObject(
                "select id from auth_role where code = 'SYSTEM_ADMIN'", Long.class);
        String assignment = ADMIN_USERS + "/" + USER_ID + "/roles/" + protectedRole;
        mvc.perform(put(assignment).header(HttpHeaders.AUTHORIZATION, administrator))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("AUTH_INVALID_ROLE_INPUT"));
        mvc.perform(delete(assignment).header(HttpHeaders.AUTHORIZATION, administrator))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("AUTH_LAST_ADMINISTRATOR"));

        String roleCode = "INVALID_" + UUID.randomUUID().toString().replace("-", "").toUpperCase(Locale.ROOT);
        mvc.perform(post(ADMIN_ROLES).header(HttpHeaders.AUTHORIZATION, administrator)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(roleBody(roleCode, "auth:user:manage")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("AUTH_ROLE_PERMISSION_NOT_ASSIGNABLE"));
        assertEquals(0L, jdbc.queryForObject(
                "select count(*) from auth_role where code = ?", Long.class, roleCode));
        assertEquals(1L, jdbc.queryForObject("""
                select count(*) from auth_user_role where user_id = ? and role_id = ?
                """, Long.class, USER_ID, protectedRole));
    }

    @Test
    void permissionCatalogKeepsAssignableOptionsAndCanShowProtectedPermissions() throws Exception {
        String administrator = roleAdministrator();
        mvc.perform(get(ADMIN_PERMISSIONS).header(HttpHeaders.AUTHORIZATION, administrator))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.code == 'auth:user:manage')]").isEmpty());
        mvc.perform(get(ADMIN_PERMISSIONS).header(HttpHeaders.AUTHORIZATION, administrator)
                        .param("assignableOnly", "false"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.code == 'auth:user:read' && @.apiAssignable == true)]").isNotEmpty())
                .andExpect(jsonPath("$.data[?(@.code == 'auth:user:manage' && @.apiAssignable == false)]").isNotEmpty());
    }

    @Test
    void editsAndDisablesManagedRoleWithoutReplacingUserJwt() throws Exception {
        String administrator = roleAdministrator();
        String username = "role-editor-test-" + UUID.randomUUID();
        String userId = accounts.create(username, "角色权限测试", PASSWORD, "SYSTEM").id();
        String employee = login(username, PASSWORD);
        String roleCode = "EDIT_" + UUID.randomUUID().toString().replace("-", "").toUpperCase(Locale.ROOT);

        var created = mvc.perform(post(ADMIN_ROLES).header(HttpHeaders.AUTHORIZATION, administrator)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(roleBody(roleCode, "auth:user:read")))
                .andExpect(status().isCreated())
                .andReturn();
        String roleId = JsonPath.read(created.getResponse().getContentAsString(), "$.data.id");
        String role = ADMIN_ROLES + "/" + roleId;
        String assignment = ADMIN_USERS + "/" + userId + "/roles/" + roleId;
        String user = ADMIN_USERS + "/" + userId;
        String protectedRole = ADMIN_ROLES + "/" + jdbc.queryForObject(
                "select id from auth_role where code = 'SYSTEM_ADMIN'", String.class);

        mvc.perform(put(assignment).header(HttpHeaders.AUTHORIZATION, administrator)).andExpect(status().isOk());
        mvc.perform(get(user).header(HttpHeaders.AUTHORIZATION, employee)).andExpect(status().isOk());
        mvc.perform(get(role).header(HttpHeaders.AUTHORIZATION, administrator))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.permissionCodes[0]").value("auth:user:read"));
        mvc.perform(put(role).header(HttpHeaders.AUTHORIZATION, employee)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(roleUpdateBody("越权", "auth:user:read")))
                .andExpect(status().isForbidden());
        mvc.perform(put(protectedRole).header(HttpHeaders.AUTHORIZATION, administrator)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(roleUpdateBody("越权", "auth:user:read")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("AUTH_ROLE_NOT_API_MANAGED"));
        mvc.perform(put(protectedRole + "/enabled").header(HttpHeaders.AUTHORIZATION, administrator)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"enabled\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("AUTH_ROLE_NOT_API_MANAGED"));

        mvc.perform(put(role).header(HttpHeaders.AUTHORIZATION, administrator)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(roleUpdateBody("非法替换", "auth:user:manage")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("AUTH_ROLE_PERMISSION_NOT_ASSIGNABLE"));
        mvc.perform(get(role).header(HttpHeaders.AUTHORIZATION, administrator))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("动态测试角色"))
                .andExpect(jsonPath("$.data.permissionCodes[0]").value("auth:user:read"));
        mvc.perform(get(user).header(HttpHeaders.AUTHORIZATION, employee)).andExpect(status().isOk());

        mvc.perform(put(role).header(HttpHeaders.AUTHORIZATION, administrator)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"新岗位\",\"permissionCodes\":[]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("新岗位"))
                .andExpect(jsonPath("$.data.permissionCodes").isEmpty());
        mvc.perform(get(user).header(HttpHeaders.AUTHORIZATION, employee)).andExpect(status().isForbidden());

        mvc.perform(put(role).header(HttpHeaders.AUTHORIZATION, administrator)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(roleUpdateBody("新岗位", "auth:user:read")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.permissionCodes[0]").value("auth:user:read"));
        mvc.perform(get(user).header(HttpHeaders.AUTHORIZATION, employee)).andExpect(status().isOk());

        for (boolean enabled : new boolean[] {false, true}) {
            mvc.perform(put(role + "/enabled").header(HttpHeaders.AUTHORIZATION, administrator)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"enabled\":" + enabled + "}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.data.enabled").value(enabled));
            mvc.perform(get(user).header(HttpHeaders.AUTHORIZATION, employee))
                    .andExpect(enabled ? status().isOk() : status().isForbidden());
        }
        assertEquals(1L, jdbc.queryForObject("""
                select count(*) from auth_user_role where user_id = ? and role_id = ?
                """, Long.class, Long.valueOf(userId), Long.valueOf(roleId)));
        assertEquals(4L, jdbc.queryForObject("""
                select count(*) from auth_audit_event where target_type = 'ROLE' and target_id = ?
                  and event_type in ('ROLE_UPDATED', 'ROLE_DISABLED', 'ROLE_ENABLED')
                """, Long.class, roleId));
    }

    private static String roleUpdateBody(String name, String permissionCode) {
        return """
                {"name":"%s","permissionCodes":["%s"]}
                """.formatted(name, permissionCode);
    }

    @Test
    @ExtendWith(OutputCaptureExtension.class)
    void correlatesAuthenticatedMutationsAndRejectedRequestsWithServerRequestIds(CapturedOutput output) throws Exception {
        String headerName = "X-Request-Id";
        String administrator = roleAdministrator();
        String username = "correlation-test-" + UUID.randomUUID();
        var createdAccount = mvc.perform(post(ADMIN_USERS).header(HttpHeaders.AUTHORIZATION, administrator)
                        .header(headerName, "untrusted-client-id")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"%s","displayName":"请求关联测试","password":"%s"}
                                """.formatted(username, PASSWORD)))
                .andExpect(status().isCreated())
                .andExpect(header().exists(headerName))
                .andReturn().getResponse();
        String accountRequestId = createdAccount.getHeader(headerName);
        assertNotEquals("untrusted-client-id", accountRequestId);
        String userId = JsonPath.read(createdAccount.getContentAsString(), "$.data.id");
        assertEquals(1L, jdbc.queryForObject("""
                select count(*) from auth_audit_event
                where event_type = 'ACCOUNT_CREATED' and actor_subject = ? and target_id = ? and request_id = ?
                """, Long.class, Long.toString(USER_ID), userId, accountRequestId));

        String roleCode = "CORRELATION_" + UUID.randomUUID().toString().replace("-", "").toUpperCase(Locale.ROOT);
        var createdRole = mvc.perform(post(ADMIN_ROLES).header(HttpHeaders.AUTHORIZATION, administrator)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(roleBody(roleCode, "auth:user:read")))
                .andExpect(status().isCreated()).andReturn().getResponse();
        String roleId = JsonPath.read(createdRole.getContentAsString(), "$.data.id");

        String assignment = ADMIN_USERS + "/" + userId + "/roles/" + roleId;
        var denied = mvc.perform(put(assignment).header(HttpHeaders.AUTHORIZATION, loginAfterCompletingPassword(username)))
                .andExpect(status().isForbidden())
                .andExpect(header().exists(headerName))
                .andReturn().getResponse();
        var unauthenticated = mvc.perform(put(assignment))
                .andExpect(status().isUnauthorized())
                .andExpect(header().exists(headerName))
                .andReturn().getResponse();
        assertNotEquals(denied.getHeader(headerName), unauthenticated.getHeader(headerName));
        assertEquals(1L, jdbc.queryForObject("""
                select count(*) from auth_audit_event
                where event_type = 'ADMIN_ACCESS_DENIED' and outcome = 'DENIED' and request_id = ?
                """, Long.class, denied.getHeader(headerName)));
        assertTrue(output.getOut().lines().anyMatch(line ->
                line.contains("requestId=" + denied.getHeader(headerName)) && line.contains("status=403")));
        assertTrue(output.getOut().lines().anyMatch(line ->
                line.contains("requestId=" + unauthenticated.getHeader(headerName)) && line.contains("status=401")));

        String grantedRequestId;
        MDC.put("requestId", "outer-request");
        try {
            grantedRequestId = mvc.perform(put(assignment).header(HttpHeaders.AUTHORIZATION, administrator))
                    .andExpect(status().isOk())
                    .andExpect(header().exists(headerName))
                    .andReturn().getResponse().getHeader(headerName);
            assertEquals("outer-request", MDC.get("requestId"));
        } finally {
            MDC.remove("requestId");
        }
        assertNotEquals(accountRequestId, grantedRequestId);
        assertEquals(1L, jdbc.queryForObject("""
                select count(*) from auth_audit_event
                where event_type = 'ROLE_GRANTED' and actor_subject = ? and target_id = ?
                  and details ->> 'roleId' = ? and request_id = ?
                """, Long.class, Long.toString(USER_ID), userId, roleId, grantedRequestId));
    }

    @Test
    void jpaAuditsRoleCreationAndRoleEditsWithTheAuthenticatedOperator() throws Exception {
        String administrator = roleAdministrator();
        var jwt = jwtDecoder.decode(administrator.substring("Bearer ".length()));
        String roleCode = "JPA_AUDIT_" + UUID.randomUUID().toString().replace("-", "").toUpperCase(Locale.ROOT);

        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(new JwtAuthenticationToken(jwt, List.of()));
        SecurityContextHolder.setContext(context);
        Long roleId;
        try {
            roleId = new TransactionTemplate(transactions).execute(status ->
                    roles.save(AuthRoleEntity.createManagedGlobal(roleCode, "审计角色")).getId());
        } finally {
            SecurityContextHolder.clearContext();
        }

        RoleAudit created = readRoleAudit(roleId);
        assertEquals(Long.toString(USER_ID), created.createdBy());
        assertEquals(created.createdBy(), created.updatedBy());
        assertEquals(created.createdAt(), created.updatedAt());

        String editorName = "role-auditor-test-" + UUID.randomUUID();
        String editorId = accounts.create(editorName, "第二位管理员", PASSWORD, "SYSTEM").id();
        jdbc.update("""
                insert into auth_user_role (user_id, role_id, granted_by)
                select ?, id, 'SYSTEM' from auth_role where code = 'SYSTEM_ADMIN'
                """, Long.valueOf(editorId));
        String editor = login(editorName, PASSWORD);
        String rolePath = ADMIN_ROLES + "/" + roleId;

        mvc.perform(put(rolePath).header(HttpHeaders.AUTHORIZATION, editor)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name":"审计角色改名","permissionCodes":[]}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("审计角色改名"));
        RoleAudit renamed = readRoleAudit(roleId);
        assertEquals(created.createdBy(), renamed.createdBy());
        assertEquals(created.createdAt(), renamed.createdAt());
        assertEquals(editorId, renamed.updatedBy());
        assertTrue(renamed.updatedAt().isAfter(created.updatedAt()));

        mvc.perform(put(rolePath).header(HttpHeaders.AUTHORIZATION, administrator)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(roleUpdateBody("审计角色改名", "auth:user:read")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.permissionCodes[0]").value("auth:user:read"));
        RoleAudit permissionsEdited = readRoleAudit(roleId);
        assertEquals(created.createdBy(), permissionsEdited.createdBy());
        assertEquals(created.createdAt(), permissionsEdited.createdAt());
        assertEquals(Long.toString(USER_ID), permissionsEdited.updatedBy());
        assertTrue(permissionsEdited.updatedAt().isAfter(renamed.updatedAt()));
        assertEquals(1L, jdbc.queryForObject("""
                select count(*) from auth_audit_event where event_type = 'ROLE_UPDATED'
                and target_id = ? and details -> 'permissionsAdded' = '["auth:user:read"]'::jsonb
                """, Long.class, roleId.toString()));
        jdbc.update("delete from auth_user_role where user_id = ?", Long.valueOf(editorId));
    }

    private RoleAudit readRoleAudit(Long roleId) {
        return jdbc.queryForObject("""
                select created_by, created_at, updated_by, updated_at from auth_role where id = ?
                """, (row, index) -> new RoleAudit(row.getString("created_by"),
                row.getObject("created_at", OffsetDateTime.class), row.getString("updated_by"),
                row.getObject("updated_at", OffsetDateTime.class)), roleId);
    }

    /**
     * 用于比较角色行在不同写入阶段的审计字段。
     */
    private record RoleAudit(String createdBy, OffsetDateTime createdAt, String updatedBy, OffsetDateTime updatedAt) {
    }

    @Test
    void provisionsOnlyWhenNoUsableAdministratorRemains() throws Exception {
        String first = "bootstrap-" + UUID.randomUUID();
        String second = "recovery-" + UUID.randomUUID();
        assertEquals(0L, jdbc.queryForObject("""
                select count(*) from auth_user_role assignment
                join auth_user account on account.id = assignment.user_id
                join auth_role role on role.id = assignment.role_id
                where account.enabled and role.code = 'SYSTEM_ADMIN' and role.scope = 'GLOBAL'
                """, Long.class));
        try {
            administrators.provision(first, "首位管理员", PASSWORD, 1440);
            assertThrows(IllegalStateException.class,
                    () -> administrators.provision(second, "恢复管理员", PASSWORD, 1440));
            String authenticated = loginAfterCompletingPassword(first);
            mvc.perform(get(ADMIN_PERMISSIONS).header(HttpHeaders.AUTHORIZATION, authenticated))
                    .andExpect(status().isOk());
            Long accountId = jdbc.queryForObject("select id from auth_user where username = ?", Long.class, first);
            mvc.perform(put(ADMIN_USERS + "/{id}/enabled", accountId)
                            .header(HttpHeaders.AUTHORIZATION, authenticated)
                            .contentType(MediaType.APPLICATION_JSON).content("{\"enabled\":false}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value("AUTH_LAST_ADMINISTRATOR"));
            mvc.perform(post(ADMIN_USERS + "/{id}/password-reset", accountId)
                            .header(HttpHeaders.AUTHORIZATION, authenticated)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"newPassword\":\"" + PASSWORD + "\"}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value("AUTH_LAST_ADMINISTRATOR"));
            mvc.perform(get(ADMIN_PERMISSIONS).header(HttpHeaders.AUTHORIZATION, authenticated))
                    .andExpect(status().isOk());
            assertEquals(true, jdbc.queryForObject("select enabled from auth_user where id = ?", Boolean.class, accountId));
            assertEquals(false, jdbc.queryForObject(
                    "select must_change_password from auth_user_credential where user_id = ?", Boolean.class, accountId));
            assertEquals(0L, jdbc.queryForObject("""
                    select count(*) from auth_audit_event where target_id = ?
                    and event_type in ('ACCOUNT_DISABLED', 'PASSWORD_RESET')
                    """, Long.class, accountId.toString()));

            // 模拟迁移前遗留的待改密账号。不可用的过期凭据不参与正常认证。
            jdbc.update("""
                    update auth_user_credential set must_change_password = true,
                    password_changed_at = now() - interval '25 hours' where user_id = ?
                    """, accountId);
            administrators.provision(second, "恢复管理员", PASSWORD, 1440);
            assertThrows(IllegalStateException.class,
                    () -> administrators.provision(first, "拒绝重复覆盖", PASSWORD, 1440));
        } finally {
            jdbc.update("""
                    delete from auth_user_role where user_id in (select id from auth_user where username in (?, ?))
                    """, first, second);
        }
    }

    @Test
    void countsOnlyCompletePermissionsOfOneUsableAdministrator() {
        long first = Long.parseLong(accounts.create("guard-first-" + UUID.randomUUID(), "账号管理员",
                PASSWORD, "FIXTURE").id());
        long second = Long.parseLong(accounts.create("guard-second-" + UUID.randomUUID(), "角色管理员",
                PASSWORD, "FIXTURE").id());
        long pending = Long.parseLong(accounts.createTemporary("guard-pending-" + UUID.randomUUID(), "待改密管理员",
                PASSWORD, "FIXTURE").id());
        long accountsRole = -860101L;
        long rolesRole = -860102L;
        try {
            // 模拟升级前已有受控授权，只验证资格和写入保护。产品授予边界由独立 HTTP 用例验证。
            seedManagementRole(accountsRole, "GUARD_ACCOUNT_ACTIONS", "auth:user:%");
            seedManagementRole(rolesRole, "GUARD_ROLE_ACTIONS", "auth:role:%");
            seedManagementGrant(first, accountsRole);
            seedManagementGrant(second, rolesRole);
            seedManagementGrant(pending, accountsRole);
            seedManagementGrant(pending, rolesRole);
            var required = Set.of("auth:user:read", "auth:user:manage", "auth:user:reset-password", "auth:user:set-enabled",
                    "auth:role:read", "auth:role:create", "auth:role:update", "auth:role:grant");
            assertFalse(globalPermissions.hasAdministrator(required, required.size()));

            seedManagementGrant(second, accountsRole);
            assertTrue(globalPermissions.hasAdministrator(required, required.size()));
            assertEquals("AUTH_LAST_ADMINISTRATOR", assertThrows(WmsException.class,
                    () -> accounts.setEnabled(second, false, "FIXTURE")).errorCode().code());
            assertEquals("AUTH_LAST_ADMINISTRATOR", assertThrows(WmsException.class,
                    () -> roleManagement.setEnabled(rolesRole, false, "FIXTURE")).errorCode().code());
            assertEquals("AUTH_LAST_ADMINISTRATOR", assertThrows(WmsException.class,
                    () -> roleManagement.update(rolesRole, "权限清空", Set.of(), "FIXTURE")).errorCode().code());
            assertEquals("AUTH_LAST_ADMINISTRATOR", assertThrows(WmsException.class,
                    () -> roleManagement.revoke(second, rolesRole, "FIXTURE")).errorCode().code());
            assertTrue(globalPermissions.hasAdministrator(required, required.size()));

            seedManagementGrant(first, rolesRole);
            accounts.setEnabled(second, false, "FIXTURE");
            assertTrue(globalPermissions.hasAdministrator(required, required.size()));
            assertEquals("AUTH_LAST_ADMINISTRATOR", assertThrows(WmsException.class,
                    () -> accounts.setEnabled(first, false, "FIXTURE")).errorCode().code());
            assertThrows(IllegalStateException.class, () -> administrators.provision(
                    "guard-provision-" + UUID.randomUUID(), "重复开通", PASSWORD, 1440));
        } finally {
            jdbc.update("delete from auth_user_role where user_id in (?, ?, ?)", first, second, pending);
            jdbc.update("delete from auth_role_permission where role_id in (?, ?)", accountsRole, rolesRole);
            jdbc.update("delete from auth_role where id in (?, ?)", accountsRole, rolesRole);
        }
    }

    @Test
    void concurrentAdministratorDisablesPreserveOneAccountAndItsSession() throws Exception {
        var first = accounts.create("guard-a-" + UUID.randomUUID(), "管理员 A", PASSWORD, "FIXTURE");
        var second = accounts.create("guard-b-" + UUID.randomUUID(), "管理员 B", PASSWORD, "FIXTURE");
        long firstId = Long.parseLong(first.id());
        long secondId = Long.parseLong(second.id());
        try {
            // 两名存量管理员用于并发断言，关系属于隔离测试夹具。
            long administratorRole = jdbc.queryForObject(
                    "select id from auth_role where code = 'SYSTEM_ADMIN' and scope = 'GLOBAL'", Long.class);
            seedManagementGrant(firstId, administratorRole);
            seedManagementGrant(secondId, administratorRole);
            login(first.username(), PASSWORD);
            login(second.username(), PASSWORD);
            var start = new CyclicBarrier(2);
            try (var workers = Executors.newFixedThreadPool(2)) {
                var disableFirst = workers.submit(disableAdministrator(firstId, second.id(), start));
                var disableSecond = workers.submit(disableAdministrator(secondId, first.id(), start));
                assertNotEquals(disableFirst.get(15, TimeUnit.SECONDS), disableSecond.get(15, TimeUnit.SECONDS));
            }
            assertEquals(1L, jdbc.queryForObject(
                    "select count(*) from auth_user where id in (?, ?) and enabled", Long.class, firstId, secondId));
            assertEquals(1L, jdbc.queryForObject("""
                    select count(*) from auth_session where user_id in (?, ?) and revoked_at is null
                    """, Long.class, firstId, secondId));
            assertEquals(1L, jdbc.queryForObject("""
                    select count(*) from auth_audit_event where target_id in (?, ?) and event_type = 'ACCOUNT_DISABLED'
                    """, Long.class, first.id(), second.id()));
        } finally {
            jdbc.update("delete from auth_user_role where user_id in (?, ?)", firstId, secondId);
        }
    }

    private void seedManagementRole(long id, String code, String permissionPrefix) {
        jdbc.update("""
                insert into auth_role (id, code, name, scope, api_managed, created_by, updated_by)
                values (?, ?, ?, 'GLOBAL', true, 'FIXTURE', 'FIXTURE')
                """, id, code, code);
        jdbc.update("""
                insert into auth_role_permission (role_id, permission_id, scope)
                select ?, p.id, p.scope from auth_role_permission r
                join auth_permission p on p.id = r.permission_id and p.scope = r.scope
                join auth_role admin on admin.id = r.role_id and admin.scope = r.scope
                where admin.code = 'SYSTEM_ADMIN' and admin.scope = 'GLOBAL' and p.code like ?
                """, id, permissionPrefix);
    }

    private void seedManagementGrant(long subject, long role) {
        jdbc.update("insert into auth_user_role (user_id, role_id, granted_by) values (?, ?, 'FIXTURE')",
                subject, role);
    }

    private Callable<Boolean> disableAdministrator(long subject, String actor, CyclicBarrier start) {
        return () -> {
            start.await(5, TimeUnit.SECONDS);
            try {
                accounts.setEnabled(subject, false, actor);
                return true;
            } catch (WmsException denied) {
                assertEquals("AUTH_LAST_ADMINISTRATOR", denied.errorCode().code());
                return false;
            } catch (AccessDeniedException staleActor) {
                return false;
            }
        };
    }

    @Test
    void retainsHistoricalLoginAfterCleaningExpiredSessionAndRefreshCredential() throws Exception {
        String token = roleAdministrator();
        long sessionId = Long.parseLong(jwtDecoder.decode(token.substring(7)).getClaimAsString("sid"));
        jdbc.update("""
                update auth_session set created_at = now() - interval '63 days',
                                        expires_at = now() - interval '62 days' where id = ?
                """, sessionId);
        jdbc.update("update auth_audit_event set occurred_at = now() - interval '63 days' where session_id = ?", sessionId);
        sessionCleanup.cleanup(OffsetDateTime.now(ZoneOffset.UTC).minusDays(1), 500);
        assertEquals(0L, jdbc.queryForObject("select count(*) from auth_session where id = ?", Long.class, sessionId));
        assertEquals(0L, jdbc.queryForObject(
                "select count(*) from auth_refresh_credential where session_id = ?", Long.class, sessionId));
        mvc.perform(post(LOGIN_HISTORY).header(HttpHeaders.AUTHORIZATION, login())
                        .contentType(MediaType.APPLICATION_JSON).content("""
                                {"pageNo":1,"pageSize":20,"params":{"userId":%d,"from":"%s","to":"%s"}}
                                """.formatted(USER_ID, OffsetDateTime.now(ZoneOffset.UTC).minusDays(64),
                                OffsetDateTime.now(ZoneOffset.UTC).minusDays(62))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.records[?(@.sessionId == '%d')]".formatted(sessionId)).isNotEmpty());
    }

    @Test
    void grantsAndRevokesLocaleMaintenanceOnTheSameBearerToken() throws Exception {
        String administrator = roleAdministrator();
        String username = "locale-writer-" + UUID.randomUUID();
        String userId = accounts.create(username, "语言维护员", PASSWORD, "SYSTEM").id();
        String bearer = login(username, PASSWORD);
        String body = "{\"localeCode\":\"en-GB\",\"displayName\":\"English\",\"nativeName\":\"English\"}";
        mvc.perform(post(LOCALES).header(HttpHeaders.AUTHORIZATION, bearer)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isForbidden());
        var role = mvc.perform(post(ADMIN_ROLES).header(HttpHeaders.AUTHORIZATION, administrator)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(roleBody("LOCALE_" + UUID.randomUUID().toString().replace("-", ""), "i18n:locale:write")))
                .andExpect(status().isCreated()).andReturn().getResponse();
        String roleId = JsonPath.read(role.getContentAsString(), "$.data.id");
        String path = ADMIN_USERS + "/" + userId + "/roles/" + roleId;
        mvc.perform(put(path).header(HttpHeaders.AUTHORIZATION, administrator)).andExpect(status().isOk());
        mvc.perform(get("/auth/me").header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.id").value(userId))
                .andExpect(jsonPath("$.data.displayName").value("语言维护员")).andExpect(jsonPath("$.data.enabled").value(true))
                .andExpect(jsonPath("$.data.roles.length()").value(1))
                .andExpect(jsonPath("$.data.permissions[0]").value("i18n:locale:write"));
        mvc.perform(post(LOCALES).header(HttpHeaders.AUTHORIZATION, bearer)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk());
        mvc.perform(delete(path).header(HttpHeaders.AUTHORIZATION, administrator)).andExpect(status().isOk());
        mvc.perform(get("/auth/me").header(HttpHeaders.AUTHORIZATION, bearer))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.roles").isEmpty())
                .andExpect(jsonPath("$.data.permissions").isEmpty());
        mvc.perform(post(LOCALES).header(HttpHeaders.AUTHORIZATION, bearer)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isForbidden());
        verify(localeManagementService).create(any(CreateLocale.class), eq(userId));
        mvc.perform(post("/auth/admin/authorization-history/page").header(HttpHeaders.AUTHORIZATION, administrator)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"pageNo\":1,\"pageSize\":20}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.records[?(@.eventType == 'ROLE_REVOKED')]").isNotEmpty());
    }

    @Test
    void completesTemporaryPasswordExactlyOnceBeforeBusinessLogin() throws Exception {
        accounts.resetPassword(USER_ID, PASSWORD, true, "SYSTEM");
        var body = """
                {"username":"%s","temporaryPassword":"%s","newPassword":"account-final-password-for-test"}
                """.formatted(USERNAME, PASSWORD);
        mvc.perform(post("/auth/password/complete").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.accessToken").doesNotExist());
        mvc.perform(post("/auth/password/complete").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isUnauthorized());
        login(USERNAME, "account-final-password-for-test");
    }

    @Test
    void requiresSameOriginCustomHeaderBeforeCookieOperations() throws Exception {
        var first = loginResponse(USERNAME, PASSWORD);
        for (String path : List.of(LOGIN, "/auth/refresh", "/auth/logout")) {
            mvc.perform(post(path).cookie(first.getCookie(COOKIE)).header(HttpHeaders.AUTHORIZATION, bearer(first)))
                    .andExpect(status().isForbidden()).andExpect(header().doesNotExist(HttpHeaders.SET_COOKIE));
            mvc.perform(sessionPost(path).cookie(first.getCookie(COOKIE)).header("Sec-Fetch-Site", "same-site"))
                    .andExpect(status().isForbidden()).andExpect(header().doesNotExist(HttpHeaders.SET_COOKIE));
        }
        mvc.perform(get("/auth/me").cookie(first.getCookie(COOKIE))).andExpect(status().isUnauthorized());
        mvc.perform(get("/auth/me").header(HttpHeaders.AUTHORIZATION, bearer(first))).andExpect(status().isOk());
    }

    @Test
    void successfulAccountSwitchRevokesOnlyThePriorBrowserSession() throws Exception {
        String nextUser = "switch-" + UUID.randomUUID();
        accounts.create(nextUser, "另一个账号", PASSWORD, "SYSTEM");
        var first = loginResponse(USERNAME, PASSWORD);
        var otherBrowser = loginResponse(USERNAME, PASSWORD);
        var switched = mvc.perform(sessionPost(LOGIN).cookie(first.getCookie(COOKIE))
                        .contentType(MediaType.APPLICATION_JSON).content(loginBody(nextUser, PASSWORD)))
                .andExpect(status().isOk()).andReturn().getResponse();
        mvc.perform(get("/auth/me").header(HttpHeaders.AUTHORIZATION, bearer(first))).andExpect(status().isUnauthorized());
        mvc.perform(get("/auth/me").header(HttpHeaders.AUTHORIZATION, bearer(otherBrowser))).andExpect(status().isOk());
        mvc.perform(get("/auth/me").header(HttpHeaders.AUTHORIZATION, bearer(switched)))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.username").value(nextUser));
    }

    @Test
    void refreshesExistingSessionAndRevokesItOnCredentialReplay() throws Exception {
        var first = loginResponse(USERNAME, PASSWORD);
        String oldToken = JsonPath.read(first.getContentAsString(), "$.data.accessToken");
        var originalCookie = first.getCookie(COOKIE);
        assertTrue(originalCookie.isHttpOnly());
        assertTrue(originalCookie.getSecure());
        assertEquals("Strict", originalCookie.getAttribute("SameSite"));
        assertEquals("/api/auth", originalCookie.getPath());
        assertTrue(originalCookie.getMaxAge() > 0 && originalCookie.getMaxAge() <= 21600);
        long sessionId = Long.parseLong(jwtDecoder.decode(oldToken).getClaimAsString("sid"));
        jdbc.update("update auth_session set expires_at = now() + interval '2 minutes' where id = ?", sessionId);
        var next = mvc.perform(sessionPost("/auth/refresh").cookie(originalCookie))
                .andExpect(status().isOk()).andExpect(jsonPath("$.data.refreshToken").doesNotExist())
                .andReturn().getResponse();
        String access = JsonPath.read(next.getContentAsString(), "$.data.accessToken");
        var newCookie = next.getCookie(COOKIE);
        assertNotEquals(originalCookie.getValue(), newCookie.getValue());
        assertTrue(newCookie.getMaxAge() > 0 && newCookie.getMaxAge() <= 120);
        assertEquals(jwtDecoder.decode(oldToken).getClaimAsString("sid"), jwtDecoder.decode(access).getClaimAsString("sid"));
        mvc.perform(sessionPost("/auth/refresh").cookie(originalCookie))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.SET_COOKIE, containsString("Max-Age=0")));
        mvc.perform(get(LOCALES).header(HttpHeaders.AUTHORIZATION, "Bearer " + access))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void concurrentConsumptionOfOneCookieRotatesOnceAndRevokesOnReplay() throws Exception {
        var login = loginResponse(USERNAME, PASSWORD);
        // JwtDecoder 同时校验数据库会话；必须在并发重放撤销之前取得 sid。
        long sessionId = Long.parseLong(jwtDecoder.decode(bearer(login).substring(7)).getClaimAsString("sid"));
        var cookie = login.getCookie(COOKIE);
        var start = new CyclicBarrier(2);
        Callable<Integer> refresh = () -> {
            start.await(5, TimeUnit.SECONDS);
            return mvc.perform(sessionPost("/auth/refresh").cookie(cookie)).andReturn().getResponse().getStatus();
        };
        try (var workers = Executors.newFixedThreadPool(2)) {
            var first = workers.submit(refresh);
            var second = workers.submit(refresh);
            var statuses = List.of(first.get(10, TimeUnit.SECONDS), second.get(10, TimeUnit.SECONDS));
            assertTrue(statuses.contains(200) && statuses.contains(401));
        }
        mvc.perform(get("/auth/me").header(HttpHeaders.AUTHORIZATION, bearer(login))).andExpect(status().isUnauthorized());
        assertEquals(1L, jdbc.queryForObject(
                "select count(*) from auth_session where user_id = ? and revoke_reason = 'REFRESH_REPLAY'",
                Long.class, USER_ID));
        assertEquals(1L, jdbc.queryForObject("""
                select count(*) from auth_refresh_credential where session_id = ? and consumed_at is null
                """, Long.class, sessionId));
        assertEquals(1L, jdbc.queryForObject("""
                select count(*) from auth_refresh_credential where session_id = ? and consumed_at is not null
                """, Long.class, sessionId));
    }

    @Test
    void localizesAuthenticationErrorsAndPrefersStoredTranslations() throws Exception {
        String invalidLogin = loginBody(USERNAME, "wrong-password");
        mvc.perform(sessionPost(LOGIN).locale(Locale.ENGLISH).contentType(MediaType.APPLICATION_JSON).content(invalidLogin))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("AUTH_INVALID_CREDENTIALS"))
                .andExpect(jsonPath("$.message").value("Invalid username or password"));
        mvc.perform(sessionPost(LOGIN).locale(Locale.SIMPLIFIED_CHINESE)
                        .contentType(MediaType.APPLICATION_JSON).content(invalidLogin))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("账号或密码无效"));

        var refresh = sessionPost("/auth/refresh").locale(Locale.ENGLISH)
                .cookie(new Cookie(COOKIE, "invalid"));
        mvc.perform(refresh).andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, containsString("no-store")))
                .andExpect(jsonPath("$.code").value("AUTH_INVALID_REFRESH_TOKEN"))
                .andExpect(jsonPath("$.message").value("Invalid refresh credential or session"));

        when(messageResolver.resolve(eq("system.auth.request.invalid_refresh_token"), eq(Locale.ENGLISH)))
                .thenReturn("Please sign in again");
        mvc.perform(refresh).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Please sign in again"));

        when(messageResolver.resolve(eq("system.auth.request.invalid_refresh_token"), eq(Locale.ENGLISH)))
                .thenThrow(new org.springframework.dao.DataAccessResourceFailureException("test i18n store unavailable"));
        mvc.perform(refresh).andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid refresh credential or session"));
    }

    @Test
    void refusesOverLimitLoginBeforePasswordVerification() throws Exception {
        jdbc.execute("delete from auth_login_limit");
        try {
            for (int attempt = 0; attempt < 3; attempt++) {
                mvc.perform(sessionPost(LOGIN).with(request -> {
                            request.setRemoteAddr("192.0.2.35");
                            return request;
                        }).contentType(MediaType.APPLICATION_JSON).content(loginBody(USERNAME, "wrong-password")))
                        .andExpect(status().isUnauthorized());
            }
            mvc.perform(sessionPost(LOGIN).with(request -> {
                        request.setRemoteAddr("192.0.2.35");
                        return request;
                    }).locale(Locale.ENGLISH).contentType(MediaType.APPLICATION_JSON).content(loginBody(USERNAME, PASSWORD)))
                    .andExpect(status().isTooManyRequests())
                    .andExpect(jsonPath("$.code").value("AUTH_LOGIN_RATE_EXCEEDED"))
                    .andExpect(jsonPath("$.message").value("Too many authentication requests. Try again later"));
            assertEquals(0L, jdbc.queryForObject(
                    "select count(*) from auth_session where user_id = ?", Long.class, USER_ID));
            // 失败认证已独立提交额度；成功认证只释放本次账号额度，不清空历史失败。
            assertEquals(3, jdbc.queryForObject("select attempts from auth_login_limit where bucket_key = ?",
                    Integer.class, "USER:" + USERNAME));
            assertEquals(3, jdbc.queryForObject("select attempts from auth_login_limit where bucket_key = ?",
                    Integer.class, "IP:192.0.2.35"));
            login();
            assertEquals(3, jdbc.queryForObject("select attempts from auth_login_limit where bucket_key = ?",
                    Integer.class, "USER:" + USERNAME));
        } finally {
            jdbc.execute("delete from auth_login_limit");
        }
    }

    @Test
    void rejectsAllBusinessWritesForAnAuthenticatedUserWithoutPermissions() throws Exception {
        String bearer = login();
        var writeRequests = List.of(
                post(LOCALES), put(LOCALES + "/1"), delete(LOCALES + "/1"),
                post("/i18n/messages"), put("/i18n/messages/wms.test"),
                put("/i18n/messages/wms.test/translations/en-US"),
                post("/uom-category/save"), delete("/uom-category/1"));
        for (var request : writeRequests) {
            mvc.perform(request).andExpect(status().isUnauthorized());
            mvc.perform(request.header(HttpHeaders.AUTHORIZATION, bearer)
                            .contentType(MediaType.APPLICATION_JSON).content("{}"))
                    .andExpect(status().isForbidden());
        }
        org.mockito.Mockito.verifyNoInteractions(localeManagementService);
    }

    @Test
    void localeWriteUsesTheAuthenticatedWmsUserAsOperator() throws Exception {
        mvc.perform(post(LOCALES).header(HttpHeaders.AUTHORIZATION, roleAdministrator())
                        .header("X-User-Id", "999999")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"localeCode":"en-GB","displayName":"English","nativeName":"English"}
                                """))
                .andExpect(status().isOk());

        verify(localeManagementService).create(any(CreateLocale.class), eq(Long.toString(USER_ID)));
    }

    private String roleAdministrator() throws Exception {
        jdbc.update("""
                insert into auth_user_role (user_id, role_id, granted_by)
                select ?, id, 'SYSTEM' from auth_role where code = 'SYSTEM_ADMIN'
                """, USER_ID);
        return login();
    }

    private static String roleBody(String code, String permissionCode) {
        return """
                {"code":"%s","name":"动态测试角色","permissionCodes":["%s"]}
                """.formatted(code, permissionCode);
    }

    @Test
    void loginHistorySurvivesSessionCleanupAndHonorsConfiguredTtls() throws Exception {
        String username = "audit-login-" + UUID.randomUUID();
        String userId = accounts.create(username, "审计测试", PASSWORD, "SYSTEM").id();
        String admin = roleAdministrator();
        mvc.perform(sessionPost(LOGIN).contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody(username, "wrong-password-for-audit")))
                .andExpect(status().isUnauthorized());

        var loginResult = mvc.perform(sessionPost(LOGIN).contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody(username.toUpperCase(Locale.ROOT), PASSWORD))
                        .header(HttpHeaders.USER_AGENT, "WMS audit verification")
                        .with(request -> {
                            request.setRemoteAddr("192.0.2.17");
                            return request;
                        }))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.expiresIn").value(300))
                .andExpect(header().exists("X-Request-Id"))
                .andReturn();
        String token = "Bearer " + JsonPath.read(loginResult.getResponse().getContentAsString(), "$.data.accessToken");
        assertEquals(21600L, jdbc.queryForObject("""
                select extract(epoch from expires_at - created_at)::bigint
                from auth_session where user_id = ?
                """, Long.class, Long.valueOf(userId)));
        String sessionId = jdbc.queryForObject(
                "select id::text from auth_session where user_id = ?", String.class, Long.valueOf(userId));

        mvc.perform(post(LOGIN_HISTORY).header(HttpHeaders.AUTHORIZATION, token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pageNo\":1,\"pageSize\":20}"))
                .andExpect(status().isForbidden());
        mvc.perform(sessionPost("/auth/logout").cookie(loginResult.getResponse().getCookie(COOKIE)))
                .andExpect(status().isOk());
        jdbc.update("delete from auth_session where id = ?", Long.valueOf(sessionId));

        mvc.perform(post(LOGIN_HISTORY).header(HttpHeaders.AUTHORIZATION, admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"pageNo\":1,\"pageSize\":2}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.records.length()").value(2));

        OffsetDateTime now = OffsetDateTime.now(ZoneOffset.UTC);
        mvc.perform(post(LOGIN_HISTORY).header(HttpHeaders.AUTHORIZATION, admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"pageNo":1,"pageSize":20,"params":{"username":"%s","from":"%s","to":"%s"}}
                                """.formatted(username, now.minusDays(1), now.plusMinutes(1))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.total").value(3))
                .andExpect(jsonPath("$.data.records[0].eventType").value("LOGOUT"))
                .andExpect(jsonPath("$.data.records[0].sessionId").value(sessionId))
                .andExpect(jsonPath("$.data.records[1].eventType").value("LOGIN_SUCCESS"))
                .andExpect(jsonPath("$.data.records[1].sessionId").value(sessionId))
                .andExpect(jsonPath("$.data.records[1].requestId").value(loginResult.getResponse().getHeader("X-Request-Id")))
                .andExpect(jsonPath("$.data.records[1].sourceIp").value("192.0.2.0/24"))
                .andExpect(jsonPath("$.data.records[1].userAgent").value("WMS audit verification"))
                .andExpect(jsonPath("$.data.records[2].eventType").value("LOGIN_FAILED"))
                .andExpect(jsonPath("$.data.records[2].username").value(username));
    }

    @Test
    void loginReturnsServerErrorAndRollsBackSessionWhenSuccessAuditCannotBeWritten() throws Exception {
        Long credentialsBefore = jdbc.queryForObject("select count(*) from auth_refresh_credential", Long.class);
        jdbc.execute("""
                alter table auth_audit_event add constraint test_reject_login_success
                check (event_type <> 'LOGIN_SUCCESS' or target_id <> '860001') not valid
                """);
        try {
            mvc.perform(sessionPost(LOGIN).contentType(MediaType.APPLICATION_JSON).content(loginBody(USERNAME, PASSWORD)))
                    .andExpect(status().isInternalServerError())
                    .andExpect(jsonPath("$.code").value("INTERNAL_SERVER_ERROR"))
                    .andExpect(jsonPath("$.data.accessToken").doesNotExist());
            assertEquals(0L, jdbc.queryForObject(
                    "select count(*) from auth_session where user_id = ?", Long.class, USER_ID));
            assertEquals(credentialsBefore, jdbc.queryForObject(
                    "select count(*) from auth_refresh_credential", Long.class));
            assertEquals(1, jdbc.queryForObject("select attempts from auth_login_limit where bucket_key = ?",
                    Integer.class, "USER:" + USERNAME));
        } finally {
            jdbc.execute("alter table auth_audit_event drop constraint test_reject_login_success");
        }
    }

    private String login() throws Exception {
        return login("  AUTH-TEST-OPERATOR ", PASSWORD);
    }

    private String login(String username, String password) throws Exception {
        return bearer(loginResponse(username, password));
    }

    private static String bearer(MockHttpServletResponse response) throws Exception {
        return "Bearer " + JsonPath.read(response.getContentAsString(), "$.data.accessToken");
    }

    private static MockHttpServletRequestBuilder sessionPost(String path) {
        return post(path).header("X-WMS-CSRF", "1");
    }

    private MockHttpServletResponse loginResponse(String username, String password) throws Exception {
        var result = mvc.perform(sessionPost(LOGIN)
                        .with(request -> {
                            request.setRemoteAddr("192.0.2." + nextSource++);
                            return request;
                        })
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody(username, password)))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.CACHE_CONTROL, containsString("no-store")))
                .andExpect(jsonPath("$.data.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.data.refreshToken").doesNotExist())
                .andReturn();
        return result.getResponse();
    }

    private String loginAfterCompletingPassword(String username) throws Exception {
        String password = "final-local-auth-test-password";
        mvc.perform(post("/auth/password/complete")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"%s","temporaryPassword":"%s","newPassword":"%s"}
                                """.formatted(username, PASSWORD, password)))
                .andExpect(status().isOk());
        return login(username, password);
    }

    private static String loginBody(String username, String password) {
        return """
                {"username":"%s","password":"%s"}
                """.formatted(username, password);
    }

    /**
     * 启动认证相关装配，并复用实际的语言查询接口验证访问边界。
     */
    @Configuration
    @EnableAutoConfiguration
    @EntityScan({"com.everhaven.wms.system.auth.entity", "com.everhaven.wms.system.i18n.entity"})
    @EnableJpaRepositories({"com.everhaven.wms.system.auth.repository", "com.everhaven.wms.system.i18n.repository"})
    @ComponentScan("com.everhaven.wms.system.auth")
    @Import({SecurityConfig.class, DatabaseCredentialConfig.class, AdminAccessDeniedHandler.class,
            WmsConfig.class, WmsExceptionHandler.class,
            LocaleManagementController.class, RequestCorrelationFilter.class, JpaAuditConfig.class})
    static class AuthTestApplication {
    }
}
