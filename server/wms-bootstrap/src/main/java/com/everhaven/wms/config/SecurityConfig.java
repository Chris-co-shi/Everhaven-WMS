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
import org.springframework.security.web.SecurityFilterChain;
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
    @Bean
    @ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
    public SecurityFilterChain chain(HttpSecurity http, AuthGlobalAuthorization permissions,
                                     AdminAccessDeniedHandler accessDenied) throws Exception {
        var localeWrite = permission(permissions, "i18n:locale:write");
        var messageWrite = permission(permissions, "i18n:message:write");
        var categoryWrite = permission(permissions, "masterdata:uom-category:write");
        String[] readPaths = {"/i18n/locales", "/i18n/locales/{id}", "/i18n/messages", "/i18n/messages/{messageKey}",
                "/uom-category/{id}", "/auth/admin/users/{id}", "/auth/admin/roles",
                "/auth/admin/permissions", "/auth/admin/roles/{roleId}", "/auth/admin/users/{userId}/roles"};
        return http
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .csrf(AbstractHttpConfigurer::disable)
                .logout(AbstractHttpConfigurer::disable)
                .authorizeHttpRequests(auth -> auth
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        .requestMatchers(HttpMethod.POST, "/auth/login", "/auth/password/complete", "/auth/refresh").permitAll()
                        .requestMatchers(HttpMethod.POST, "/i18n/locales").access(localeWrite)
                        .requestMatchers(HttpMethod.PUT, "/i18n/locales/{id}").access(localeWrite)
                        .requestMatchers(HttpMethod.DELETE, "/i18n/locales/{id}").access(localeWrite)
                        .requestMatchers(HttpMethod.POST, "/i18n/messages").access(messageWrite)
                        .requestMatchers(HttpMethod.PUT, "/i18n/messages/{messageKey}",
                                "/i18n/messages/{messageKey}/translations/{localeCode}").access(messageWrite)
                        .requestMatchers(HttpMethod.POST, "/uom-category/save").access(categoryWrite)
                        .requestMatchers(HttpMethod.DELETE, "/uom-category/{id}").access(categoryWrite)
                        .requestMatchers(HttpMethod.GET, readPaths).authenticated()
                        .requestMatchers(HttpMethod.HEAD, readPaths).authenticated()
                        .requestMatchers(HttpMethod.POST, "/auth/logout", "/uom-category/page",
                                "/i18n/locales/page", "/i18n/messages/page",
                                "/i18n/messages/{messageKey}/translations/{localeCode}/duplicates").authenticated()
                        // 管理入口在控制器方法上检查对应的全局权限。
                        .requestMatchers(HttpMethod.POST, "/auth/admin/users", "/auth/admin/users/page",
                                "/auth/admin/users/{id}/password-reset", "/auth/admin/roles",
                                "/auth/admin/login-history/page", "/auth/admin/authorization-history/page").authenticated()
                        .requestMatchers(HttpMethod.PATCH, "/auth/admin/users/{id}").authenticated()
                        .requestMatchers(HttpMethod.PUT, "/auth/admin/users/{id}/enabled",
                                "/auth/admin/roles/{roleId}", "/auth/admin/roles/{roleId}/enabled",
                                "/auth/admin/users/{userId}/roles/{roleId}").authenticated()
                        .requestMatchers(HttpMethod.DELETE, "/auth/admin/users/{userId}/roles/{roleId}").authenticated()
                        .anyRequest().denyAll())
                .exceptionHandling(errors -> errors.accessDeniedHandler(accessDenied))
                .oauth2ResourceServer(resource -> resource.jwt(Customizer.withDefaults()))
                .build();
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
