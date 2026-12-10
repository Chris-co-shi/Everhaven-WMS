package com.everhaven.wms.system.auth.repository;

import com.everhaven.wms.system.auth.entity.AuthMenuEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

/** 提供菜单配置查询和持久化，以及变更层级前所需的事务锁。 */
public interface AuthMenuRepository extends JpaRepository<AuthMenuEntity, Long> {

    List<AuthMenuEntity> findAllByOrderBySortOrderAscIdAsc();

    /** 在同一 PostgreSQL 事务内串行执行结构读取、校验和写入，普通导航读取仍可并发。 */
    @Modifying
    @Query(value = "LOCK TABLE system_menu IN SHARE ROW EXCLUSIVE MODE", nativeQuery = true)
    void lockStructure();
}
