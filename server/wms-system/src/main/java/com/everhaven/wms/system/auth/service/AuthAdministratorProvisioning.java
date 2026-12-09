package com.everhaven.wms.system.auth.service;

import com.everhaven.wms.system.auth.dto.AuthAuditActor;
import com.everhaven.wms.system.auth.entity.AuthAuditEventEntity;
import com.everhaven.wms.system.auth.repository.AuthAuditEventRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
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

    private final JdbcClient jdbc;
    private final AuthAccountService accounts;
    private final AuthAuditEventRepository audit;

    @Transactional
    public void provision(String username, String displayName, String password, long temporaryMinutes) {
        jdbc.sql("""
                lock table auth_user, auth_user_credential, auth_user_role, auth_role in share row exclusive mode
                """).update();
        boolean hasAdministrator = jdbc.sql("""
                select exists (
                    select 1 from auth_user u
                    join auth_user_credential c on c.user_id = u.id
                    join auth_user_role a on a.user_id = u.id and a.scope = 'GLOBAL'
                    join auth_role r on r.id = a.role_id and r.scope = a.scope
                    where u.enabled and r.enabled and r.code = 'SYSTEM_ADMIN'
                      and (not c.must_change_password
                           or c.password_changed_at + :minutes * interval '1 minute' > statement_timestamp())
                )
                """).param("minutes", temporaryMinutes).query(Boolean.class).single();
        if (hasAdministrator) {
            throw new IllegalStateException("仍有有效管理员，已拒绝重复开通");
        }
        var user = accounts.createTemporary(username, displayName, password, "ADMIN_PROVISION");
        var granted = jdbc.sql("""
                insert into auth_user_role (user_id, role_id, scope, granted_by)
                select :userId, id, scope, 'ADMIN_PROVISION'
                from auth_role where code = 'SYSTEM_ADMIN' and scope = 'GLOBAL' and enabled
                returning role_id
                """).param("userId", Long.valueOf(user.id())).query(Long.class).optional()
                .orElseThrow(() -> new IllegalStateException("内置管理员角色不可用，已取消开通"));
        audit.save(AuthAuditEventEntity.roleAssignmentSuccess("ROLE_GRANTED", Long.valueOf(user.id()), granted,
                new AuthAuditActor("ADMIN_PROVISION", null), OffsetDateTime.now(ZoneOffset.UTC)));
    }
}
