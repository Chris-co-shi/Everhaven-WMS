package com.everhaven.wms.masterdata.repository;

import com.everhaven.wms.masterdata.entity.UomCategoryEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * 为计量单位分类提供 JPA 持久化接口。
 * 应用服务通过分类编码查询已有记录，以识别创建或更新时的编码冲突。
 *
 * @author 史偕成
 * @date 2026/12/05 15:17
 */

public interface UomCategoryRepository extends JpaRepository<UomCategoryEntity, Long> {

    Page<UomCategoryEntity> findByCodeContainingIgnoreCaseOrNameContainingIgnoreCase(
            String code, String name, Pageable pageable);

    Optional<UomCategoryEntity> findByCode(String code);

}
