package com.everhaven.wms.system.auth.repository;

import com.everhaven.wms.system.auth.entity.AuthPermissionEntity;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Set;

/**
 * 从有效账号及其全局角色授予实时查询业务权限。
 * 在同一查询内检查整条关联链和作用域，不依赖缓存或实体导航。
 */
public interface AuthGlobalPermissionRepository extends Repository<AuthPermissionEntity, Long> {
    String ENABLED_GLOBAL_PERMISSION_CHAIN = """
            from AuthUserRoleEntity grantRow, AuthUserEntity account, AuthRoleEntity role,
                 AuthRolePermissionEntity link, AuthPermissionEntity permission
            where grantRow.scope = 'GLOBAL'
              and account.id = grantRow.id.userId and account.enabled = true
              and role.id = grantRow.id.roleId and role.scope = grantRow.scope and role.enabled = true
              and link.id.roleId = role.id and link.scope = role.scope
              and permission.id = link.id.permissionId and permission.scope = link.scope
            """;

    String EFFECTIVE_PERMISSIONS = ENABLED_GLOBAL_PERMISSION_CHAIN + " and grantRow.id.userId = :userId";

    /** 每个账号独立汇总有效角色权限，只有可正常认证且具备全部管理动作的账号才算有效。 */
    @Query("select exists (select account.id " + ENABLED_GLOBAL_PERMISSION_CHAIN + """
              and account.credential.mustChangePassword = false
              and permission.code in :requiredCodes
            group by account.id
            having count(distinct permission.code) = :requiredCount)
            """)
    boolean hasAdministrator(@Param("requiredCodes") Set<String> requiredCodes,
                             @Param("requiredCount") long requiredCount);

    /** 判断菜单附加权限是否属于全局权限目录。 */
    @Query("select count(p) > 0 from AuthPermissionEntity p where p.scope = 'GLOBAL' and p.code = :code")
    boolean existsGlobalPermission(@Param("code") String code);

    @Query("select count(permission) > 0 " + EFFECTIVE_PERMISSIONS + " and permission.code = :permissionCode")
    boolean hasPermission(@Param("userId") Long userId, @Param("permissionCode") String permissionCode);

    @Query("select distinct permission.code " + EFFECTIVE_PERMISSIONS + " order by permission.code")
    List<String> findPermissionCodes(@Param("userId") Long userId);
}
