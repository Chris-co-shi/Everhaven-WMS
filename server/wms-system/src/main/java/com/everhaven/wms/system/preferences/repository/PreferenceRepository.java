package com.everhaven.wms.system.preferences.repository;

import com.everhaven.wms.system.preferences.entity.PreferenceEntity;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import java.util.Optional;

/** 访问系统配置单例与指定账号的个人配置。 */
public interface PreferenceRepository extends JpaRepository<PreferenceEntity, Long> {
    Optional<PreferenceEntity> findByUserId(Long userId);
    Optional<PreferenceEntity> findByUserIdIsNull();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select row from PreferenceEntity row where row.userId is null")
    Optional<PreferenceEntity> lockSystemDefaults();
}
