package com.everhaven.wms.system.auth.service;

import com.everhaven.core.security.CurrentUserProvider;
import com.everhaven.wms.common.security.WmsAuthenticatedUser;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * 从 Spring Security 的已认证 JWT 中获取 WMS 用户对象。
 */
@Component
public class JwtCurrentUser implements CurrentUserProvider<WmsAuthenticatedUser> {

    @Override
    public Optional<WmsAuthenticatedUser> find() {
        return userOf(SecurityContextHolder.getContext().getAuthentication());
    }

    @Override
    public WmsAuthenticatedUser require() {
        return find().orElseThrow(
                () -> new AuthenticationCredentialsNotFoundException("缺少已认证的 WMS 用户身份"));
    }

    static Optional<WmsAuthenticatedUser> userOf(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()
                || !(authentication.getPrincipal() instanceof Jwt jwt)) {
            return Optional.empty();
        }
        return WmsTokenClaims.readUser(jwt);
    }
}
