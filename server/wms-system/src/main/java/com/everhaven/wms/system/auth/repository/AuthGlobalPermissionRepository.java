package com.everhaven.wms.system.auth.repository;

import com.everhaven.wms.system.auth.entity.AuthUserEntity;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.List;

/**
 * 从有效账号及其全局角色授予查询业务权限，按同一授予链核对关联记录与作用域。
 */
public interface AuthGlobalPermissionRepository extends Repository<AuthUserEntity, Long> {

    String EFFECTIVE_PERMISSIONS = """
                from auth_user_role grant_row
                join auth_user account on account.id = grant_row.user_id and account.enabled
                join auth_role role on role.id = grant_row.role_id
                    and role.scope = grant_row.scope and role.enabled
                join auth_role_permission link on link.role_id = role.id and link.scope = role.scope
                join auth_permission permission on permission.id = link.permission_id
                    and permission.scope = link.scope
                where grant_row.user_id = :userId and grant_row.scope = 'GLOBAL'
            """;

    /** 判断菜单附加权限是否属于全局权限目录。 */
    @Query(value = "select exists (select 1 from auth_permission where scope = 'GLOBAL' and code = :code)",
            nativeQuery = true)
    boolean existsGlobalPermission(@Param("code") String code);

    @Query(value = "select exists (select 1 " + EFFECTIVE_PERMISSIONS
            + " and permission.code = :permissionCode)", nativeQuery = true)
    boolean hasPermission(@Param("userId") Long userId, @Param("permissionCode") String permissionCode);

    @Query(value = "select distinct permission.code " + EFFECTIVE_PERMISSIONS
            + " order by permission.code", nativeQuery = true)
    List<String> findPermissionCodes(@Param("userId") Long userId);
}
