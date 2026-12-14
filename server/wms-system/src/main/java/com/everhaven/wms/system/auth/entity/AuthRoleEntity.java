package com.everhaven.wms.system.auth.entity;

import com.everhaven.wms.common.id.SnowflakeId;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.OffsetDateTime;

/**
 * 全局角色定义。作用域、启用状态及 API 管理边界均来自持久化记录。
 */
@Getter
@Entity
@EntityListeners(AuditingEntityListener.class)
@Table(name = "auth_role")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AuthRoleEntity {

    public static final String GLOBAL = "GLOBAL";
    public static final String SYSTEM_ADMIN = "SYSTEM_ADMIN";

    @Id
    @SnowflakeId
    private Long id;

    @Column(nullable = false, unique = true, length = 64)
    private String code;

    @Column(nullable = false, length = 128)
    private String name;

    @Column(nullable = false, length = 16)
    private String scope;

    @Column(nullable = false)
    private boolean enabled;

    @Column(name = "api_managed", nullable = false)
    private boolean apiManaged;

    @Column(nullable = false)
    private long version;

    @CreatedDate
    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @CreatedBy
    @Column(name = "created_by", nullable = false, updatable = false, length = 128)
    private String createdBy;

    @LastModifiedDate
    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    @LastModifiedBy
    @Column(name = "updated_by", nullable = false, length = 128)
    private String updatedBy;

    public static AuthRoleEntity createManagedGlobal(String code, String name) {
        var role = new AuthRoleEntity();
        role.code = code;
        role.name = name;
        role.scope = GLOBAL;
        role.enabled = true;
        role.apiManaged = true;
        return role;
    }

    /** 角色写锁覆盖下，由应用服务完成可管理性和权限集合校验后切换启用状态。 */
    public void changeEnabled(boolean enabled) {
        this.enabled = enabled;
        version++;
    }

    public void rename(String name) {
        this.name = name;
    }

    /**
     * 权限集合通过关联表更新，标记角色行以触发 JPA 修改审计。
     */
    public void markDefinitionChanged(OffsetDateTime now) {
        this.updatedAt = now;
        version++;
    }

    public boolean isSystemAdministrator() {
        return GLOBAL.equals(scope) && SYSTEM_ADMIN.equals(code);
    }

    public boolean isManagedGlobal() {
        return apiManaged && GLOBAL.equals(scope) && !isSystemAdministrator();
    }
}
