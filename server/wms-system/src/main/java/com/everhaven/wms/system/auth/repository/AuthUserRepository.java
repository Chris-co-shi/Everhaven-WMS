package com.everhaven.wms.system.auth.repository;

import com.everhaven.wms.system.auth.entity.AuthUserEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/**
 * 为账号聚合提供持久化、读取和行级锁，串行协调登录与账号维护。
 */
public interface AuthUserRepository extends Repository<AuthUserEntity, Long> {

    List<AuthUserEntity> findAllById(Iterable<Long> ids);

    AuthUserEntity save(AuthUserEntity user);

    Optional<AuthUserEntity> findById(Long id);

    boolean existsById(Long id);

    @Query("select account.id from AuthUserEntity account where account.username = :username")
    Optional<Long> findIdByUsername(@Param("username") String username);

    @Query("select account.username from AuthUserEntity account where account.id = :id")
    Optional<String> findUsernameById(@Param("id") Long id);

    @Query("""
            select account from AuthUserEntity account left join account.credential credential
            where (:username is null or locate(cast(:username as String), account.username) > 0)
              and (:enabled is null or account.enabled = :enabled)
              and (:keyword is null or locate(cast(:keyword as String), account.username) > 0
                or locate(cast(:keyword as String), lower(account.displayName)) > 0
                or locate(cast(:keyword as String), lower(account.employeeNumber)) > 0)
              and (:mustChangePassword is null or coalesce(credential.mustChangePassword, false) = :mustChangePassword)
            order by case when account.username = :keyword or lower(account.employeeNumber) = :keyword
                          then 0 else 1 end, account.username, account.id
            """)
    Page<AuthUserEntity> search(@Param("username") String username, @Param("enabled") Boolean enabled,
            @Param("keyword") String keyword, @Param("mustChangePassword") Boolean mustChangePassword,
            Pageable pageable);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select account from AuthUserEntity account where account.id = :id")
    Optional<AuthUserEntity> findForUpdate(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select account from AuthUserEntity account where account.username = :username")
    Optional<AuthUserEntity> findForAuthentication(@Param("username") String username);
}
