package com.everhaven.wms.system.auth.service;

import com.everhaven.wms.system.auth.repository.AuthGlobalPermissionRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

/**
 * 账号管理方法授权组件，以当前 JWT 的用户 ID 实时读取全局权限。
 */
@Component("authGlobalAuthorization")
@RequiredArgsConstructor
public class AuthGlobalAuthorization {

    private final AuthGlobalPermissionRepository permissions;

    public boolean hasPermission(Authentication authentication, String permissionCode) {
        return JwtCurrentUser.userOf(authentication)
                .map(user -> permissions.hasPermission(user.userId(), permissionCode))
                .orElse(false);
    }
}
