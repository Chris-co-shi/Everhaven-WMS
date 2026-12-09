package com.everhaven.wms.system.auth.repository;

import com.everhaven.wms.system.auth.entity.AuthRoleEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * 保存角色定义及其权限关系，所有 API 可转授权限都以数据库标记为准。
 */
public interface AuthRoleRepository extends Repository<AuthRoleEntity, Long> {

    AuthRoleEntity save(AuthRoleEntity role);

    List<AuthRoleEntity> findByScopeOrderByCode(String scope);

    Optional<AuthRoleEntity> findByIdAndScope(Long id, String scope);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select role from AuthRoleEntity role where role.id = :roleId")
    Optional<AuthRoleEntity> findForUpdate(@Param("roleId") Long roleId);

    @Query(value = """
            select code, name, api_assignable as "apiAssignable" from auth_permission
            where scope = 'GLOBAL' and (not :assignableOnly or api_assignable)
            order by code
            """, nativeQuery = true)
    List<PermissionItem> findPermissions(@Param("assignableOnly") boolean assignableOnly);

    @Query(value = """
            select permission.code from auth_role_permission link
            join auth_permission permission on permission.id = link.permission_id and permission.scope = link.scope
            where link.role_id = :roleId and link.scope = 'GLOBAL'
            order by permission.code
            """, nativeQuery = true)
    List<String> findPermissionCodes(@Param("roleId") Long roleId);

    @Modifying
    @Query(value = """
            delete from auth_role_permission where role_id = :roleId and scope = 'GLOBAL'
            """, nativeQuery = true)
    void removeGlobalPermissions(@Param("roleId") Long roleId);

    @Modifying(flushAutomatically = true)
    @Query(value = """
            insert into auth_role_permission (role_id, permission_id, scope)
            select :roleId, id, scope from auth_permission
            where scope = 'GLOBAL' and api_assignable and code in (:codes)
            """, nativeQuery = true)
    int addAssignablePermissions(@Param("roleId") Long roleId, @Param("codes") Set<String> permissionCodes);

    @Query(value = """
            select (:allowEmpty or exists (select 1 from auth_role_permission where role_id = :roleId))
            and not exists (
                select 1 from auth_role_permission link
                left join auth_permission permission on permission.id = link.permission_id
                    and permission.scope = link.scope
                where link.role_id = :roleId
                    and (link.scope <> 'GLOBAL' or permission.id is null or not permission.api_assignable)
            )
            """, nativeQuery = true)
    boolean hasAssignablePermissionSet(@Param("roleId") Long roleId, @Param("allowEmpty") boolean allowEmpty);

    /**
     * 全局权限目录的只读投影。
     */
    interface PermissionItem {
        String getCode();

        String getName();

        boolean getApiAssignable();
    }
}
