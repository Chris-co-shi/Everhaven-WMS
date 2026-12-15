package com.everhaven.wms.config;

import com.everhaven.wms.system.auth.config.AuthSessionPolicy;
import com.everhaven.wms.system.auth.service.AuthGlobalAuthorization;
import com.everhaven.wms.system.auth.service.AuthSessionService;
import jakarta.servlet.DispatcherType;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.boot.security.autoconfigure.actuate.web.servlet.EndpointRequest;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.ProviderManager;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.authorization.AuthorizationDecision;
import org.springframework.security.authorization.AuthorizationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.csrf.CsrfFilter;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.OrRequestMatcher;
import org.springframework.security.web.access.intercept.RequestAuthorizationContext;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.util.Base64;

/**
 * 装配 WMS 本地密码认证、JWT 签发和无状态的资源服务器过滤链。
 *
 * @author 史偕成
 * @date 2026/12/07 16:10
 **/
@Configuration
@EnableMethodSecurity
@EnableConfigurationProperties(AuthSessionPolicy.class)
public class SecurityConfig {
    /** 在独立的本机管理端口开放基础运维端点。 */
    @Bean
    @Profile("prod")
    @Order(1)
    @ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
    SecurityFilterChain managementChain(HttpSecurity http, @Value("${management.server.port}") int port) throws Exception {
        return http.securityMatcher(EndpointRequest.toAnyEndpoint())
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.GET, "/actuator/health", "/actuator/health/liveness", "/actuator/health/readiness",
                                "/actuator/info",
                                "/actuator/metrics", "/actuator/metrics/{metric}")
                        .access((authentication, request) -> new AuthorizationDecision(
                                request.getRequest().getLocalPort() == port))
                        .anyRequest().denyAll())
                .build();
    }

    @Bean
    @ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
    public SecurityFilterChain chain(HttpSecurity http, AuthGlobalAuthorization permissions,
                                     AdminAccessDeniedHandler accessDenied,
                                     @Value("${wms.masterdata.units-enabled:false}") boolean unitsEnabled) throws Exception {
        var localeWrite = permission(permissions, "i18n:locale:write");
        var messageWrite = permission(permissions, "i18n:message:write");
        var translationWrite = org.springframework.security.authorization.AuthorizationManagers.anyOf(
                messageWrite, permission(permissions, "i18n:translation:write"));
        var preferenceAdmin = permission(permissions, "system:preferences:manage");
        AuthorizationManager<RequestAuthorizationContext> categoryRead =
                catalogPermission(permissions, unitsEnabled, "uom-categories:read");
        AuthorizationManager<RequestAuthorizationContext> unitRead =
                catalogPermission(permissions, unitsEnabled, "units:read");
        var paths = PathPatternRequestMatcher.withDefaults();
        var cookieRoutes = new OrRequestMatcher(paths.matcher(HttpMethod.POST, "/auth/login"),
                paths.matcher(HttpMethod.POST, "/auth/refresh"), paths.matcher(HttpMethod.POST, "/auth/logout"));
        var bearer = new BearerTokenAuthenticationConverter();
        String[] readPaths = {"/auth/me", "/auth/me/menus", "/i18n/locales", "/i18n/locales/{id}",
                "/i18n/messages", "/i18n/messages/{messageKey}",
                "/auth/admin/users/{id}", "/auth/admin/roles",
                "/auth/admin/permissions", "/auth/admin/roles/{roleId}", "/auth/admin/users/{userId}/roles",
                "/auth/admin/users/{userId}/sessions/revocations/{commandId}",
                "/auth/admin/users/{userId}/effective-permissions", "/auth/me/account", "/system/enterprise"};
        return http
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // 替代基于 HttpSession 的默认 CSRF，在同一过滤位置只保护使用 Cookie 的写入口。
                .csrf(AbstractHttpConfigurer::disable)
                .addFilterAt(new WebSessionCsrfFilter(cookieRoutes), CsrfFilter.class)
                .logout(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(auth -> auth
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers(cookieRoutes).permitAll()
                        .requestMatchers(HttpMethod.POST, "/auth/password/complete").permitAll()
                        .requestMatchers(HttpMethod.GET, "/i18n/runtime/locales", "/i18n/runtime/bootstrap").permitAll()
                        .requestMatchers(HttpMethod.GET, "/i18n/runtime/bundle").authenticated()
                        .requestMatchers(HttpMethod.GET, "/system/preferences/startup").permitAll()
                        .requestMatchers(HttpMethod.GET, "/system/preferences/defaults").access(preferenceAdmin)
                        .requestMatchers(HttpMethod.PATCH, "/system/preferences/defaults").access(preferenceAdmin)
                        .requestMatchers(HttpMethod.GET, "/system/preferences/me", "/system/preferences/options").authenticated()
                        .requestMatchers(HttpMethod.PATCH, "/system/preferences/me").authenticated()
                        .requestMatchers(HttpMethod.POST, "/system/preferences/me/reset").authenticated()
                        .requestMatchers(HttpMethod.POST, "/i18n/locales").access(localeWrite)
                        .requestMatchers(HttpMethod.PUT, "/i18n/locales/{id}").access(localeWrite)
                        .requestMatchers(HttpMethod.DELETE, "/i18n/locales/{id}").access(localeWrite)
                        .requestMatchers(HttpMethod.POST, "/i18n/messages").access(messageWrite)
                        .requestMatchers(HttpMethod.PUT, "/i18n/messages/{messageKey}").access(messageWrite)
                        .requestMatchers(HttpMethod.PUT, "/i18n/messages/{messageKey}/translations/{localeCode}")
                                .access(translationWrite)
                        .requestMatchers(HttpMethod.POST, "/i18n/messages/{messageKey}/translations/{localeCode}/restore-standard")
                                .access(translationWrite)
                        .requestMatchers(HttpMethod.POST, "/uom-category/save")
                                .access(catalogPermission(permissions, unitsEnabled, "uom-categories:write"))
                        .requestMatchers(HttpMethod.POST, "/masterdata/units/save")
                                .access(catalogPermission(permissions, unitsEnabled, "units:write"))
                        .requestMatchers(HttpMethod.GET, "/uom-category/{id}").access(categoryRead)
                        .requestMatchers(HttpMethod.HEAD, "/uom-category/{id}").access(categoryRead)
                        .requestMatchers(HttpMethod.POST, "/uom-category/page").access(categoryRead)
                        .requestMatchers(HttpMethod.GET, "/masterdata/units/{id}").access(unitRead)
                        .requestMatchers(HttpMethod.HEAD, "/masterdata/units/{id}").access(unitRead)
                        .requestMatchers(HttpMethod.POST, "/masterdata/units/page",
                                "/masterdata/units/preview-conversion", "/masterdata/units/preview-quantity").access(unitRead)
                        .requestMatchers(HttpMethod.DELETE, "/uom-category/{id}")
                                .access(catalogPermission(permissions, unitsEnabled, "uom-categories:delete"))
                        .requestMatchers(HttpMethod.GET, "/uom-category/{id}/dependencies").access(categoryRead)
                        .requestMatchers(HttpMethod.GET, "/masterdata/units/{id}/dependencies").access(unitRead)
                        .requestMatchers(HttpMethod.POST, "/uom-category/{id}/history/page")
                                .access(catalogPermission(permissions, unitsEnabled, "uom-categories:history"))
                        .requestMatchers(HttpMethod.POST, "/masterdata/units/{id}/history/page")
                                .access(catalogPermission(permissions, unitsEnabled, "units:history"))
                        .requestMatchers(HttpMethod.POST, "/uom-category/{id}/actions/{action}")
                                .access(catalogCommand(permissions, unitsEnabled, "uom-categories", false))
                        .requestMatchers(HttpMethod.POST, "/masterdata/units/{id}/actions/{action}")
                                .access(catalogCommand(permissions, unitsEnabled, "units", false))
                        .requestMatchers(HttpMethod.GET, "/uom-category/commands/{requestId}")
                                .access(catalogCommand(permissions, unitsEnabled, "uom-categories", true))
                        .requestMatchers(HttpMethod.GET, "/masterdata/units/commands/{requestId}")
                                .access(catalogCommand(permissions, unitsEnabled, "units", true))
                        .requestMatchers(HttpMethod.GET, readPaths).authenticated()
                        .requestMatchers(HttpMethod.HEAD, readPaths).authenticated()
                        .requestMatchers(HttpMethod.POST, "/i18n/locales/page", "/i18n/messages/page",
                                "/i18n/messages/{messageKey}/translations/{localeCode}/duplicates").authenticated()
                        // 管理入口在控制器方法上检查对应的全局权限。
                        .requestMatchers(HttpMethod.POST, "/auth/admin/users", "/auth/admin/users/page",
                                "/auth/admin/users/{id}/password-reset", "/auth/admin/roles",
                                "/auth/admin/login-history/page", "/auth/admin/authorization-history/page", "/auth/admin/management-history/page",
                                "/auth/admin/users/{userId}/sessions/page", "/auth/admin/users/{userId}/sessions/{sessionId}/revoke",
                                "/auth/admin/users/{userId}/sessions/revoke-all").authenticated()
                        .requestMatchers(HttpMethod.PATCH, "/auth/admin/users/{id}", "/auth/me/account").authenticated()
                        .requestMatchers(HttpMethod.POST, "/auth/me/account/password").authenticated()
                        .requestMatchers(HttpMethod.PUT, "/auth/admin/users/{id}/enabled",
                                "/auth/admin/roles/{roleId}", "/auth/admin/roles/{roleId}/enabled",
                                "/auth/admin/users/{userId}/roles/{roleId}", "/auth/admin/users/{id}/profile", "/system/enterprise").authenticated()
                        .requestMatchers(HttpMethod.DELETE, "/auth/admin/users/{userId}/roles/{roleId}").authenticated()
                        .anyRequest().denyAll())
                .exceptionHandling(errors -> errors.accessDeniedHandler(accessDenied))
                .oauth2ResourceServer(resource -> resource
                        .authenticationConverter(request -> cookieRoutes.matches(request) ? null : bearer.convert(request))
                        .jwt(Customizer.withDefaults()))
                .build();
    }

    private static AuthorizationManager<RequestAuthorizationContext> catalogCommand(
            AuthGlobalAuthorization permissions, boolean enabled, String resource, boolean receipt) {
        return (authentication, request) -> {
            String action = receipt ? request.getRequest().getParameter("operation") : request.getVariables().get("action");
            if (!enabled || action == null) return new AuthorizationDecision(false);
            String authority = switch (action) {
                case "enable", "disable", "void", "delete" -> action;
                case "save" -> receipt ? "write" : null;
                default -> null;
            };
            return new AuthorizationDecision(authority != null && permissions.hasPermission(
                    authentication.get(), "masterdata:" + resource + ":" + authority));
        };
    }

    private static AuthorizationManager<RequestAuthorizationContext> catalogPermission(
            AuthGlobalAuthorization permissions, boolean enabled, String action) {
        return enabled ? permission(permissions, "masterdata:" + action)
                : (authentication, request) -> new AuthorizationDecision(false);
    }

    private static AuthorizationManager<RequestAuthorizationContext> permission(
            AuthGlobalAuthorization permissions, String code) {
        return (authentication, request) -> new AuthorizationDecision(
                permissions.hasPermission(authentication.get(), code));
    }

    @Bean
    AuthenticationManager authenticationManager(UserDetailsService userDetails, PasswordEncoder passwordEncoder) {
        var provider = new DaoAuthenticationProvider(userDetails);
        provider.setPasswordEncoder(passwordEncoder);
        return new ProviderManager(provider);
    }

    @Bean
    SecretKey jwtSigningKey(@Value("${WMS_JWT_SECRET}") String encodedSecret) {
        byte[] keyBytes = Base64.getDecoder().decode(encodedSecret);
        if (keyBytes.length < 32) {
            throw new IllegalArgumentException("HS256 密钥解码后至少需要 32 字节");
        }
        return new SecretKeySpec(keyBytes, "HmacSHA256");
    }

    @Bean
    JwtDecoder jwtDecoder(SecretKey jwtSigningKey, AuthSessionService sessions) {
        var decoder = NimbusJwtDecoder.withSecretKey(jwtSigningKey)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();
        var timestampValidator = JwtValidators.createDefault();
        decoder.setJwtValidator(jwt -> {
            var result = timestampValidator.validate(jwt);
            return result.hasErrors() ? result : sessions.validateAccessToken(jwt);
        });
        return decoder;
    }

    @Bean
    JwtEncoder jwtEncoder(SecretKey jwtSigningKey) {
        return NimbusJwtEncoder.withSecretKey(jwtSigningKey)
                .algorithm(MacAlgorithm.HS256)
                .build();
    }
}
