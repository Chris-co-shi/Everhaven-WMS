package com.everhaven.wms.system.auth.service;

import com.everhaven.wms.common.error.WmsException;
import com.everhaven.wms.system.auth.entity.AuthUserEntity;
import com.everhaven.wms.system.auth.repository.AuthAdministratorRepository;
import com.everhaven.wms.system.auth.repository.AuthGlobalPermissionRepository;
import com.everhaven.wms.system.auth.repository.AuthUserRepository;
import com.everhaven.wms.system.auth.repository.AuthUserRoleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

import static com.everhaven.wms.system.auth.error.AuthAccountErrorCode.LAST_ADMINISTRATOR;

/**
 * 在账号与角色写事务中保护最后一个有效管理入口。
 * 调用方先取得部署侧共用的数据库锁，再取得目标行锁。检查失败时回滚当前写事务。
 */
@Component
@RequiredArgsConstructor
@Transactional(propagation = Propagation.MANDATORY)
public class AuthAdministratorGuard {

    private static final Set<String> MANAGEMENT_ACTIONS = Set.of(
            "auth:user:read", "auth:user:manage", "auth:user:reset-password", "auth:user:set-enabled",
            "auth:role:read", "auth:role:create", "auth:role:update", "auth:role:grant");

    private final AuthAdministratorRepository administrators;
    private final AuthGlobalPermissionRepository permissions;
    private final AuthUserRepository users;
    private final AuthUserRoleRepository assignments;

    void lock() {
        administrators.lockManagementState();
    }

    boolean lockAndHasAdministrator() {
        lock();
        return hasAdministrator();
    }

    /** 管理写锁内，以当前账号、角色关系及实际权限重新核对操作者。 */
    void requireSystemAdministrator(String actor) {
        long actorId;
        try {
            actorId = Long.parseLong(actor);
        } catch (NumberFormatException invalidActor) {
            throw new AccessDeniedException("操作需要有效的内置管理员身份");
        }
        if (users.findById(actorId).filter(AuthUserEntity::canSignIn).isEmpty()
                || !assignments.hasSystemAdministratorGrant(actorId, true)
                || !permissions.findPermissionCodes(actorId).containsAll(MANAGEMENT_ACTIONS)) {
            throw new AccessDeniedException("操作需要有效的内置管理员身份");
        }
    }

    void protectSystemAdministratorAccount(Long userId, String actor) {
        if (assignments.hasSystemAdministratorGrant(userId, false)) {
            requireSystemAdministrator(actor);
        }
    }

    void requirePreserved(boolean hadAdministrator) {
        if (hadAdministrator && !hasAdministrator()) {
            throw new WmsException(LAST_ADMINISTRATOR);
        }
    }

    private boolean hasAdministrator() {
        return permissions.hasAdministrator(MANAGEMENT_ACTIONS, MANAGEMENT_ACTIONS.size());
    }
}
