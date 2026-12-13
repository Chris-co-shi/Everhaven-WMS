package com.everhaven.wms.system.auth.repository;

import com.everhaven.wms.system.auth.entity.AuthPermissionEntity;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Set;

/**
 * 读取部署侧维护的全局权限目录和可转授权限，不暴露目录写入方法。
 */
public interface AuthPermissionRepository extends Repository<AuthPermissionEntity, Long> {
    @Query("""
            select p from AuthPermissionEntity p
            where p.scope = 'GLOBAL' and p.code <> 'system:menu:manage' and (:assignableOnly = false or p.apiAssignable = true)
            order by p.code
            """)
    List<AuthPermissionEntity> findGlobalPermissions(@Param("assignableOnly") boolean assignableOnly);

    List<AuthPermissionEntity> findByScopeAndApiAssignableTrueAndCodeIn(String scope, Set<String> codes);
}
