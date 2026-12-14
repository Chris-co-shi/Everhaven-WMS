package com.everhaven.wms.system.auth.service;

import com.everhaven.wms.system.auth.model.AuthAuditActor;
import com.everhaven.wms.system.auth.entity.AuthAuditEventEntity;
import com.everhaven.wms.system.auth.entity.AuthRoleEntity;
import com.everhaven.wms.system.auth.repository.AuthAuditEventRepository;
import com.everhaven.wms.system.auth.repository.AuthAdministratorRepository;
import com.everhaven.wms.system.auth.repository.AuthRoleRepository;
import com.everhaven.wms.system.auth.repository.AuthUserRoleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;

/**
 * 在没有可登录或仍能完成首次改密的管理员时，开通新的具名管理员。
 * 供部署侧的离线命令调用，与日常账号和角色变更互斥。
 */
@Service
@RequiredArgsConstructor
public class AuthAdministratorProvisioning {

    private final AuthAdministratorRepository administrators;
    private final AuthAdministratorGuard administratorGuard;
    private final AuthRoleRepository roles;
    private final AuthUserRoleRepository assignments;
    private final AuthAccountService accounts;
    private final AuthAuditEventRepository audit;

    @Transactional
    public void provision(String username, String displayName, String password, long temporaryMinutes) {
        boolean hasAdministrator = administratorGuard.lockAndHasAdministrator();
        if (hasAdministrator || administrators.hasPendingBootstrapAdministrator(temporaryMinutes)) {
            throw new IllegalStateException("仍有有效管理员，已拒绝重复开通");
        }
        var user = accounts.createTemporary(username, displayName, password, "ADMIN_PROVISION");
        var role = roles.findByCodeAndScopeAndEnabledTrue(AuthRoleEntity.SYSTEM_ADMIN, AuthRoleEntity.GLOBAL)
                .orElseThrow(() -> new IllegalStateException("内置管理员角色不可用，已取消开通"));
        Long granted = role.getId();
        if (assignments.grant(Long.valueOf(user.id()), granted, "ADMIN_PROVISION") != 1) {
            throw new IllegalStateException("管理员角色授予未成功，已取消开通");
        }
        audit.save(AuthAuditEventEntity.roleAssignmentSuccess("ROLE_GRANTED", Long.valueOf(user.id()), granted,
                new AuthAuditActor("ADMIN_PROVISION", null), OffsetDateTime.now(ZoneOffset.UTC)));
    }
}
