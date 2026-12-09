package com.everhaven.wms.system.auth.repository;

import com.everhaven.wms.system.auth.entity.AuthRoleEntity;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.List;

/**
 * 读取和维护账号的全局角色授予关系。
 */
public interface AuthRoleAssignmentRepository extends Repository<AuthRoleEntity, Long> {

    @Query(value = """
            select role.* from auth_user_role grant_row
            join auth_role role on role.id = grant_row.role_id and role.scope = grant_row.scope
            where grant_row.user_id = :userId and grant_row.scope = 'GLOBAL'
            order by role.code
            """, nativeQuery = true)
    List<AuthRoleEntity> findGlobalRoles(@Param("userId") Long userId);

    @Modifying
    @Query(value = """
            insert into auth_user_role (user_id, role_id, scope, granted_by)
            values (:userId, :roleId, 'GLOBAL', :actor)
            on conflict (user_id, role_id) do nothing
            """, nativeQuery = true)
    int grant(@Param("userId") Long userId, @Param("roleId") Long roleId, @Param("actor") String actor);

    @Modifying
    @Query(value = """
            delete from auth_user_role where user_id = :userId and role_id = :roleId and scope = 'GLOBAL'
            """, nativeQuery = true)
    int revoke(@Param("userId") Long userId, @Param("roleId") Long roleId);
}
