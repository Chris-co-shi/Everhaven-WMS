package com.everhaven.wms.system.preferences.repository;

import com.everhaven.wms.system.preferences.entity.PreferenceEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

/** 访问系统配置单例与指定账号的个人配置。 */
public interface PreferenceRepository extends JpaRepository<PreferenceEntity, Long> {
    Optional<PreferenceEntity> findByUserId(Long userId);
    Optional<PreferenceEntity> findByUserIdIsNull();
}
