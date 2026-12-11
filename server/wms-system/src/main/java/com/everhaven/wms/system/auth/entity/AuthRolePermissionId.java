package com.everhaven.wms.system.auth.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.util.Objects;

/**
 * 角色与权限配置的复合主键，保留现有数据库唯一性。
 * 主键创建后不再修改；相等性仅由两个关联 ID 决定。
 */
@Embeddable
@Getter
@EqualsAndHashCode
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AuthRolePermissionId implements Serializable {
    @Column(name = "role_id", nullable = false)
    private Long roleId;

    @Column(name = "permission_id", nullable = false)
    private Long permissionId;

    public AuthRolePermissionId(Long roleId, Long permissionId) {
        this.roleId = Objects.requireNonNull(roleId);
        this.permissionId = Objects.requireNonNull(permissionId);
    }
}
