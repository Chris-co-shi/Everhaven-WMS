package com.everhaven.wms.system.auth.repository;

import com.everhaven.wms.system.auth.entity.AuthRefreshCredentialEntity;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.Repository;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

/**
 * 刷新凭据的持久化入口。锁前仅查询标量会话 ID，不把凭据实体载入一级缓存；
 * 锁后读取受管实体，消费后 flush 再插入新摘要，以满足未消费凭据的部分唯一索引。
 */
public interface AuthRefreshCredentialRepository extends Repository<AuthRefreshCredentialEntity, String> {
    @Query("select credential.sessionId from AuthRefreshCredentialEntity credential where credential.digest = :digest")
    Optional<Long> findSessionId(@Param("digest") String digest);

    Optional<AuthRefreshCredentialEntity> findById(String digest);

    AuthRefreshCredentialEntity save(AuthRefreshCredentialEntity credential);

    void flush();
}
