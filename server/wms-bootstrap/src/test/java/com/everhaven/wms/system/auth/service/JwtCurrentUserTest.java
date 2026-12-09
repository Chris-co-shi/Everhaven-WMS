package com.everhaven.wms.system.auth.service;

import com.everhaven.wms.common.security.WmsAuthenticatedUser;
import com.everhaven.wms.system.auth.repository.AuthGlobalPermissionRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

/**
 * 验证当前用户识别及基于该身份的全局授权。
 */
class JwtCurrentUserTest {

    private final JwtCurrentUser currentUser = new JwtCurrentUser();

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void readsUserAndSessionFromAuthenticatedJwt() {
        setAuthentication(authenticatedJwt("860002", "861001"));

        var expected = new WmsAuthenticatedUser(860002L, 861001L);
        assertEquals(expected, currentUser.require());
        assertEquals(expected, currentUser.find().orElseThrow());
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = "invalid-session")
    void rejectsUserIdentityWithMissingOrInvalidSessionId(String sessionId) {
        setAuthentication(authenticatedJwt("860002", sessionId));

        assertTrue(currentUser.find().isEmpty());
        assertThrows(AuthenticationCredentialsNotFoundException.class, currentUser::require);
    }

    @Test
    void rejectsMissingOrNonJwtAuthentication() {
        assertTrue(currentUser.find().isEmpty());
        assertThrows(AuthenticationCredentialsNotFoundException.class, currentUser::require);

        setAuthentication(UsernamePasswordAuthenticationToken.authenticated("860002", null, List.of()));
        assertTrue(currentUser.find().isEmpty());
        assertThrows(AuthenticationCredentialsNotFoundException.class, currentUser::require);
    }

    @Test
    void authorizationRejectsNonAccountSubjectBeforeReadingPermissions() {
        var permissions = mock(AuthGlobalPermissionRepository.class);
        var authorization = new AuthGlobalAuthorization(permissions);

        assertFalse(authorization.hasPermission(authenticatedJwt("system", "861001"), "auth:role:read"));
        verifyNoInteractions(permissions);
    }

    private static void setAuthentication(Authentication authentication) {
        var context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(authentication);
        SecurityContextHolder.setContext(context);
    }

    private static JwtAuthenticationToken authenticatedJwt(String subject, String sessionId) {
        var builder = Jwt.withTokenValue("test-authentication")
                .header("alg", "HS256")
                .subject(subject);
        if (sessionId != null) {
            builder.claim(WmsTokenClaims.SESSION_ID, sessionId);
        }
        return new JwtAuthenticationToken(builder.build(), List.of());
    }
}
