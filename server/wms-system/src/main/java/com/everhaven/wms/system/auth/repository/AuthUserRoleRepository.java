package com.everhaven.wms.system.auth.repository;

import com.everhaven.wms.system.auth.entity.AuthRoleEntity;
import com.everhaven.wms.system.auth.entity.AuthUserRoleEntity;
import com.everhaven.wms.system.auth.entity.AuthUserRoleId;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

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
