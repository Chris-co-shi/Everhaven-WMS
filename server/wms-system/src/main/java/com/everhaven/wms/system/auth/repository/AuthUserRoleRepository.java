package com.everhaven.wms.system.auth.repository;

import com.everhaven.wms.system.auth.entity.AuthRoleEntity;
import com.everhaven.wms.system.auth.entity.AuthUserRoleEntity;
import com.everhaven.wms.system.auth.entity.AuthUserRoleId;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

/**
 * 用户角色授予关系的持久化入口；写入由应用服务持有用户和角色行锁。
 */
public interface AuthUserRoleRepository extends Repository<AuthUserRoleEntity, AuthUserRoleId> {
    @Query("""
            select role from AuthUserRoleEntity link, AuthRoleEntity role
            where link.id.userId = :userId and link.scope = 'GLOBAL'
              and role.id = link.id.roleId and role.scope = link.scope
            order by role.code
            """)
    List<AuthRoleEntity> findGlobalRoles(@Param("userId") Long userId);

    @Query("""
            select link.id.userId as userId, role.name as name from AuthUserRoleEntity link, AuthRoleEntity role
            where link.id.userId in :userIds and link.scope = 'GLOBAL'
              and role.id = link.id.roleId and role.scope = link.scope and role.enabled
            order by role.code
            """)
    List<RoleName> findEnabledRoleNames(@Param("userIds") Collection<Long> userIds);

    /** 用户管理列表按一页批量取得角色摘要。 */
    interface RoleName {
        Long getUserId();
        String getName();
    }

    /** 查询内置管理员人员关系。保护账号时也包含已有的停用角色关系。 */
    @Query("""
            select exists (select link.id.roleId from AuthUserRoleEntity link, AuthRoleEntity role
            where link.id.userId = :userId and link.scope = 'GLOBAL'
              and role.id = link.id.roleId and role.scope = link.scope and role.code = 'SYSTEM_ADMIN'
              and (:enabledRoleRequired = false or role.enabled = true))
            """)
    boolean hasSystemAdministratorGrant(@Param("userId") Long userId,
                                        @Param("enabledRoleRequired") boolean enabledRoleRequired);

    /**
     * 保留数据库原子幂等插入：重复请求不覆盖原授权时间和授权人，行数用于安全审计。
     */
    @Modifying(flushAutomatically = true)
    @Query(value = """
            insert into auth_user_role (user_id, role_id, scope, granted_by)
            values (:userId, :roleId, 'GLOBAL', :actor)
            on conflict (user_id, role_id) do nothing
            """, nativeQuery = true)
    int grant(@Param("userId") Long userId, @Param("roleId") Long roleId, @Param("actor") String actor);

    /**
     * 条件删除仅作用于全局授予；不加载或级联删除账号、角色，行数用于安全审计。
     */
    @Modifying
    @Query("""
            delete from AuthUserRoleEntity link
            where link.id.userId = :userId and link.id.roleId = :roleId and link.scope = 'GLOBAL'
            """)
    int revoke(@Param("userId") Long userId, @Param("roleId") Long roleId);
}
