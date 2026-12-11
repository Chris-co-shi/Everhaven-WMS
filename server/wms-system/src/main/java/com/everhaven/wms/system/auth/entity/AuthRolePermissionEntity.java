package com.everhaven.wms.system.auth.entity;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.domain.Persistable;

/**
 * 角色与权限的独立配置关系，新增使用已校验的全局角色和权限 ID。
 * 复合主键预先赋值，通过 Persistable 明确新实体身份，避免新增误走 merge。
 */
@Entity
@Table(name = "auth_role_permission")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AuthRolePermissionEntity implements Persistable<AuthRolePermissionId> {
    @EmbeddedId
    private AuthRolePermissionId id;

    @Column(nullable = false, length = 16)
    private String scope;

    @Transient
    private boolean newEntity = true;

    public static AuthRolePermissionEntity global(Long roleId, Long permissionId) {
        var link = new AuthRolePermissionEntity();
        link.id = new AuthRolePermissionId(roleId, permissionId);
        link.scope = AuthRoleEntity.GLOBAL;
        return link;
    }

    @Override
    public boolean isNew() {
        return newEntity;
    }

    @PostLoad
    @PostPersist
    private void markExisting() {
        newEntity = false;
    }
}
