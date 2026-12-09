package com.everhaven.wms.system.auth.service;

import com.everhaven.wms.system.auth.entity.AuthUserCredentialEntity;
import com.everhaven.wms.system.auth.entity.AuthUserEntity;
import com.everhaven.wms.system.auth.error.AuthRequestErrorCode;
import com.everhaven.wms.system.auth.repository.AuthUserRepository;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NonNull;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.InternalAuthenticationServiceException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 为 Spring Security 的账号密码认证加载当前账号与密码哈希。
 * 调用方提供登录事务，确保账号锁的生命周期覆盖认证和会话创建。
 */
@Service
@RequiredArgsConstructor
public class AuthUserDetailsService implements UserDetailsService {

    private final AuthUserRepository users;

    static AuthenticatedAccount authenticate(AuthenticationManager manager, String username, String password) {
        String normalized = AuthUserEntity.normalizeUsername(username);
        if (normalized.isEmpty() || normalized.length() > AuthUserEntity.USERNAME_MAX_LENGTH
                || password == null || password.isEmpty() || password.length() > 1024) {
            throw new BadCredentialsException(AuthRequestErrorCode.INVALID_CREDENTIALS.code());
        }
        var request = UsernamePasswordAuthenticationToken.unauthenticated(normalized, password);
        var result = manager.authenticate(request);
        if (!(result.getPrincipal() instanceof AuthenticatedAccount account)) {
            throw new InternalAuthenticationServiceException("本地认证未返回 WMS 账号身份");
        }
        return account;
    }

    @Override
    public UserDetails loadUserByUsername(@NonNull String username) {
        AuthUserEntity user = users.findForAuthentication(username)
                .orElseThrow(() -> new UsernameNotFoundException(AuthRequestErrorCode.INVALID_CREDENTIALS.code()));
        AuthUserCredentialEntity credential = user.getCredential();
        if (credential == null) {
            throw new UsernameNotFoundException(AuthRequestErrorCode.INVALID_CREDENTIALS.code());
        }
        return new AuthenticatedAccount(user, credential);
    }

    /**
     * 登录流程使用的本地账号身份，复用 Spring User 的凭证擦除机制。
     * 账号状态在完成密码校验后统一判定。
     */
    static final class AuthenticatedAccount extends User {

        private final Long userId;
        private final boolean canSignIn;

        AuthenticatedAccount(AuthUserEntity user, AuthUserCredentialEntity credential) {
            super(user.getUsername(), credential.getPasswordHash(), List.of());
            this.userId = user.getId();
            this.canSignIn = user.isEnabled() && !credential.isMustChangePassword();
        }

        Long userId() {
            return userId;
        }

        boolean canSignIn() {
            return canSignIn;
        }
    }
}
