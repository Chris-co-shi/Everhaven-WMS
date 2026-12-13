package com.everhaven.wms.system.auth.repository;

import com.everhaven.wms.system.auth.entity.AuthRolePermissionEntity;
import com.everhaven.wms.system.auth.entity.AuthRolePermissionId;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.List;

/**
 * 在角色写锁覆盖的事务内维护角色权限关系，包含对历史异常关联的拒绝检查。
 */
public interface AuthRolePermissionRepository extends Repository<AuthRolePermissionEntity, AuthRolePermissionId> {
    @Query("""
            select link from AuthRolePermissionEntity link, AuthPermissionEntity permission
            where link.id.roleId = :roleId and link.scope = :scope
              and permission.id = link.id.permissionId and permission.code <> 'system:menu:manage'
            """)
    List<AuthRolePermissionEntity> findEditableLinks(@Param("roleId") Long roleId, @Param("scope") String scope);

    <S extends AuthRolePermissionEntity> S save(S link);

    void delete(AuthRolePermissionEntity link);

    @Query("""
            select p.code from AuthRolePermissionEntity link, AuthPermissionEntity p
            where link.id.roleId = :roleId and link.scope = 'GLOBAL'
              and p.id = link.id.permissionId and p.scope = link.scope and p.code <> 'system:menu:manage'
            order by p.code
            """)
    List<String> findPermissionCodes(@Param("roleId") Long roleId);

    /**
     * 调用方已锁定角色。空集合只在允许时通过；错误作用域、缺失权限或不可转授权限均使检查失败。
     */
    @Query("""
            select case when
                (:allowEmpty = true or exists (
                    select 1 from AuthRolePermissionEntity present, AuthPermissionEntity permission
                    where present.id.roleId = :roleId and present.id.permissionId = permission.id
                      and permission.code <> 'system:menu:manage'))
                and not exists (
                    select 1 from AuthRolePermissionEntity link
                    where link.id.roleId = :roleId
                    and not exists (select 1 from AuthPermissionEntity retired
                        where retired.id = link.id.permissionId and retired.code = 'system:menu:manage')
                    and (link.scope <> 'GLOBAL' or not exists (
                            select 1 from AuthPermissionEntity p
                            where p.id = link.id.permissionId and p.scope = link.scope
                              and p.apiAssignable = true)))
                then true else false end
            from AuthRoleEntity role where role.id = :roleId
            """)
    boolean hasAssignablePermissionSet(@Param("roleId") Long roleId, @Param("allowEmpty") boolean allowEmpty);
}
