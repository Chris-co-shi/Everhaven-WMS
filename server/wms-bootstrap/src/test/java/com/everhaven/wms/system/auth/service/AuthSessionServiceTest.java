package com.everhaven.wms.system.auth.service;

import com.everhaven.wms.system.auth.config.AuthSessionPolicy;
import com.everhaven.wms.system.auth.model.LoginAuditContext;
import com.everhaven.wms.system.auth.repository.AuthAuditEventRepository;
import com.everhaven.wms.system.auth.repository.AuthRefreshCredentialRepository;
import com.everhaven.wms.system.auth.repository.AuthSessionRepository;
import com.everhaven.wms.system.auth.repository.AuthUserRepository;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.InternalAuthenticationServiceException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.oauth2.jwt.JwtEncoder;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

/**
 * 验证认证提供者返回异常身份时，会话服务在写入之前终止登录。
 */
class AuthSessionServiceTest {

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = "unexpected-principal")
    void rejectsUnexpectedPrincipalBeforeCreatingSession(String principal) {
        var sessions = mock(AuthSessionRepository.class);
        var audit = mock(AuthAuditEventRepository.class);
        AuthenticationManager manager = request ->
                UsernamePasswordAuthenticationToken.authenticated(principal, null, List.of());
        var encoder = mock(JwtEncoder.class);
        var service = new AuthSessionService(manager, sessions, encoder,
                new AuthSessionPolicy("wms", "wms", 15, 8), audit, mock(AuthUserRepository.class),
                mock(AuthRefreshCredentialRepository.class));

        assertThrows(InternalAuthenticationServiceException.class,
                () -> service.login("operator", "password", new LoginAuditContext(null, null, null)));
        verifyNoInteractions(sessions, audit, encoder);
    }
}
