package com.everhaven.wms.system.auth.repository;

import com.everhaven.wms.system.auth.entity.AuthRoleEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/**
 * 保存角色定义及状态；角色权限关系由独立 Repository 维护。
 */
public interface AuthRoleRepository extends Repository<AuthRoleEntity, Long> {

    List<AuthRoleEntity> findAllById(Iterable<Long> ids);

    AuthRoleEntity save(AuthRoleEntity role);

    List<AuthRoleEntity> findByScopeOrderByCode(String scope);

    Optional<AuthRoleEntity> findByIdAndScope(Long id, String scope);

    Optional<AuthRoleEntity> findByCodeAndScopeAndEnabledTrue(String code, String scope);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select role from AuthRoleEntity role where role.id = :roleId")
    Optional<AuthRoleEntity> findForUpdate(@Param("roleId") Long roleId);
}
