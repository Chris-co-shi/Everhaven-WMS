package com.everhaven.wms.system.auth.repository;

import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.Optional;

/**
 * 登录限流窗口的 PostgreSQL 原子操作，不将热点窗口加载成受管实体。
 * 占用独立提交，认证失败不能退还额度；成功释放加入认证事务并仅作用于原窗口。
 */
@Repository
@RequiredArgsConstructor
public class AuthLoginLimitRepository {
    private final EntityManager entityManager;

    /**
     * 使用写入 CTE 返回原子占用后的窗口截止时间，满额时无返回行。
     * 语句时间由数据库提供，保持跨实例时间口径。
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public Optional<OffsetDateTime> take(String key, int seconds, int max) {
        var query = entityManager.createNativeQuery("""
                with reserved as (
                    insert into auth_login_limit as current (bucket_key, expires_at, attempts)
                    values (:key, statement_timestamp() + :seconds * interval '1 second', 1)
                    on conflict (bucket_key) do update set
                        expires_at = case when current.expires_at <= statement_timestamp()
                                          then excluded.expires_at else current.expires_at end,
                        attempts = case when current.expires_at <= statement_timestamp()
                                        then 1 else current.attempts + 1 end
                    where current.expires_at <= statement_timestamp() or current.attempts < :max
                    returning expires_at
                )
                select expires_at from reserved
                """, OffsetDateTime.class);
        return Optional.ofNullable((OffsetDateTime) query.setParameter("key", key)
                .setParameter("seconds", seconds).setParameter("max", max).getSingleResultOrNull());
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void release(String key, OffsetDateTime expiry) {
        entityManager.createNativeQuery("""
                update auth_login_limit set attempts = attempts - 1
                where bucket_key = :key and expires_at = :expiry and attempts > 0
                """).setParameter("key", key).setParameter("expiry", expiry).executeUpdate();
    }
}
