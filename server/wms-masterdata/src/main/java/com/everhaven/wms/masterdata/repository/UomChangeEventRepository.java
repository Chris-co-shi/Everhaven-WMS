package com.everhaven.wms.masterdata.repository;

import com.everhaven.wms.masterdata.model.UomAction;
import com.everhaven.wms.masterdata.model.UomObjectType;
import com.everhaven.wms.masterdata.entity.UomChangeEvent;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.OffsetDateTime;
import java.util.Optional;
import java.util.UUID;

/** 计量目录审计事实与原操作者命令回执的持久化访问。 */
public interface UomChangeEventRepository extends JpaRepository<UomChangeEvent, Long> {

    // 请求还没有持久化行时，使用事务锁串行化同一回执键。唯一索引保留最终约束。
    @Query(value = "select 1 from pg_advisory_xact_lock(hashtextextended(:key, 0))", nativeQuery = true)
    int lockReceipt(@Param("key") String key);

    Optional<UomChangeEvent> findByActorIdAndObjectTypeAndActionAndRequestIdAndResult(
            String actorId, UomObjectType objectType, UomAction action, UUID requestId, String result);

    @Query("""
            select e from UomChangeEvent e where e.objectType = :type and e.objectId = :objectId
              and e.action = coalesce(:action, e.action)
              and e.occurredAt >= coalesce(:from, e.occurredAt)
              and e.occurredAt < :to
            """)
    Page<UomChangeEvent> history(@Param("type") UomObjectType type, @Param("objectId") Long objectId,
                                 @Param("action") UomAction action, @Param("from") OffsetDateTime from,
                                 @Param("to") OffsetDateTime to,
                                 Pageable pageable);
}
