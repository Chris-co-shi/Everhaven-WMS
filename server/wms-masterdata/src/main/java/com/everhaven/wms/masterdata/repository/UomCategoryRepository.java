package com.everhaven.wms.masterdata.repository;

import com.everhaven.wms.masterdata.entity.UomCategoryEntity;
import com.everhaven.wms.masterdata.entity.UomStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

/** 分类目录的分页、精确编码查询和跨单位写入所需的根行锁。 */
public interface UomCategoryRepository extends JpaRepository<UomCategoryEntity, Long> {

    @Query("""
            select c from UomCategoryEntity c
            where c.status = coalesce(:status, c.status)
              and (locate(lower(:keyword), lower(c.code)) > 0 or locate(lower(:keyword), lower(c.name)) > 0)
            """)
    Page<UomCategoryEntity> search(@Param("keyword") String keyword, @Param("status") UomStatus status,
                                   Pageable pageable);

    @Query(value = "select * from uom_category where lower(code) = lower(:code)", nativeQuery = true)
    Optional<UomCategoryEntity> findByBusinessCode(@Param("code") String code);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select c from UomCategoryEntity c where c.id = :id")
    Optional<UomCategoryEntity> lockById(@Param("id") Long id);
}
