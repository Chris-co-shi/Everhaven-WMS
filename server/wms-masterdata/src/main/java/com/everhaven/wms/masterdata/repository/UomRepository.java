package com.everhaven.wms.masterdata.repository;

import com.everhaven.wms.masterdata.entity.UomEntity;
import com.everhaven.wms.masterdata.entity.UomStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

/** 单位查询和持久化；目录写命令先取得所属分类锁。 */
public interface UomRepository extends JpaRepository<UomEntity, Long> {

    @Query(value = "select * from md_uom where lower(code) = lower(:code)", nativeQuery = true)
    Optional<UomEntity> findByBusinessCode(@Param("code") String code);

    @Query("select u.category.id from UomEntity u where u.id = :id")
    Optional<Long> findCategoryId(@Param("id") Long id);

    Optional<UomEntity> findByCategoryIdAndReferenceUnitTrueAndStatusNot(Long categoryId, UomStatus status);

    boolean existsByCategoryIdAndRefNumIsNotNullAndReferenceUnitFalseAndStatusNot(Long categoryId, UomStatus status);

    long countByCategoryId(Long categoryId);

    long countByCategoryIdAndStatusNot(Long categoryId, UomStatus status);

    @EntityGraph(attributePaths = "category")
    @Query("""
            select u from UomEntity u
            where u.category.id = coalesce(:categoryId, u.category.id)
              and u.status = coalesce(:status, u.status)
              and (locate(lower(:keyword), lower(u.code)) > 0 or locate(lower(:keyword), lower(u.name)) > 0)
            """)
    Page<UomEntity> search(@Param("keyword") String keyword, @Param("categoryId") Long categoryId,
                           @Param("status") UomStatus status, Pageable pageable);
}
