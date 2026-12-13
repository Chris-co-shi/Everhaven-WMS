package com.everhaven.wms.system.auth.service;

import com.everhaven.wms.common.error.WmsException;
import com.everhaven.wms.system.auth.repository.AuthAdministratorRepository;
import com.everhaven.wms.system.auth.repository.AuthGlobalPermissionRepository;
import lombok.RequiredArgsConstructor;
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
            "auth:user:read", "auth:user:manage", "auth:role:read",
            "auth:role:create", "auth:role:update", "auth:role:grant");

    private final AuthAdministratorRepository administrators;
    private final AuthGlobalPermissionRepository permissions;

    void lock() {
        administrators.lockManagementState();
    }

    boolean lockAndHasAdministrator() {
        lock();
        return hasAdministrator();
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
