package com.everhaven.wms.system.auth.entity;

import com.everhaven.wms.common.id.SnowflakeId;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

/**
 * 后端识别的权限目录。权限编码、作用域和可转授标记由部署侧维护，
 * 管理 API 只读取此实体，不新增或修改权限定义。
 */
@Getter
@Entity
@Table(name = "auth_permission")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AuthPermissionEntity {
    @Id
    @SnowflakeId
    private Long id;

    @Column(nullable = false, unique = true, length = 128)
    private String code;

    @Column(nullable = false, length = 128)
    private String name;

    @Column(nullable = false, length = 16)
    private String scope;

    @Column(name = "api_assignable", nullable = false)
    private boolean apiAssignable;
}
