package com.everhaven.wms.masterdata.repository;

import com.everhaven.wms.masterdata.entity.UomCategoryEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * @author 史偕成
 * @date 2026/12/05 15:17
 **/

public interface UomCategoryRepository extends JpaRepository<UomCategoryEntity, Long> {

    Optional<UomCategoryEntity> findByCode(String code);

}
