package com.everhaven.wms.system.auth.repository;

import com.everhaven.wms.system.auth.entity.AuthUserEntity;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

/**
 * 部署侧管理员恢复开通的专用持久化操作。
 * 表锁覆盖账号、凭据及角色关系；有效性检查沿用 PostgreSQL 语句时间。
 * 仅在管理员开通事务内调用，不暴露普通账号管理操作。
 */
public interface AuthAdministratorRepository extends Repository<AuthUserEntity, Long> {
    @Modifying
    @Query(value = """
            lock table auth_user, auth_user_credential, auth_user_role, auth_role in share row exclusive mode
            """, nativeQuery = true)
    void lockForProvisioning();

    @Query(value = """
            select exists (
                select 1 from auth_user u
                join auth_user_credential c on c.user_id = u.id
                join auth_user_role a on a.user_id = u.id and a.scope = 'GLOBAL'
                join auth_role r on r.id = a.role_id and r.scope = a.scope
                where u.enabled and r.enabled and r.code = 'SYSTEM_ADMIN'
                  and (not c.must_change_password
                       or c.password_changed_at + :minutes * interval '1 minute' > statement_timestamp())
            )
            """, nativeQuery = true)
    boolean hasUsableAdministrator(@Param("minutes") long temporaryMinutes);
}
