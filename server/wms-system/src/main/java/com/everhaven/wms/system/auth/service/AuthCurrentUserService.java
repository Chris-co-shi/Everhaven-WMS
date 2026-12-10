package com.everhaven.wms.system.auth.service;

import com.everhaven.core.security.CurrentUserProvider;
import com.everhaven.wms.common.security.WmsAuthenticatedUser;
import com.everhaven.wms.system.auth.dto.AuthCurrentUserView;
import com.everhaven.wms.system.auth.entity.AuthRoleEntity;
import com.everhaven.wms.system.auth.entity.AuthUserEntity;
import com.everhaven.wms.system.auth.repository.AuthGlobalPermissionRepository;
import com.everhaven.wms.system.auth.repository.AuthRoleAssignmentRepository;
import com.everhaven.wms.system.auth.repository.AuthUserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationCredentialsNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

/**
 * 在同一个数据库快照中读取当前账号资料、生效角色及权限。
 */
@Service
@RequiredArgsConstructor
public class AuthCurrentUserService {

    private final AuthGlobalPermissionRepository permissions;
    private final AuthUserRepository users;
    private final AuthRoleAssignmentRepository assignments;
    private final CurrentUserProvider<WmsAuthenticatedUser> current;

    @Transactional(readOnly = true, isolation = Isolation.REPEATABLE_READ)
    public AuthCurrentUserView currentUser() {
        long userId = current.require().userId();
        var user = users.findById(userId).filter(AuthUserEntity::isEnabled)
                .orElseThrow(() -> new AuthenticationCredentialsNotFoundException("当前账号不可用"));
        var roles = assignments.findGlobalRoles(userId).stream()
                .filter(AuthRoleEntity::isEnabled).map(AuthRoleEntity::getCode).toList();
        return new AuthCurrentUserView(user.getId().toString(), user.getUsername(), user.getDisplayName(),
                user.isEnabled(), roles, permissions.findPermissionCodes(userId));
    }
}
