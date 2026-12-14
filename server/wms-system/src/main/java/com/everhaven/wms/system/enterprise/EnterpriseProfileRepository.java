package com.everhaven.wms.system.enterprise;

import org.springframework.data.jpa.repository.JpaRepository;

/** 读取企业档案，修改通过受管单例及数据库乐观版本写入。 */
public interface EnterpriseProfileRepository extends JpaRepository<EnterpriseProfile, Long> {
}
