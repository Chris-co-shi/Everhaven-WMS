package com.everhaven.wms.system.auth.entity;

import com.everhaven.wms.common.id.SnowflakeId;
import com.everhaven.wms.system.auth.dto.AuthMenuModels.MenuDefinition;
import com.everhaven.wms.system.auth.dto.AuthMenuModels.MenuType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EntityListeners;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.CreatedBy;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedBy;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.OffsetDateTime;

/** 导航配置节点，编码在创建后固定，层级变更由菜单服务在事务锁内校验。 */
@Getter
@Entity
@Table(name = "system_menu")
@EntityListeners(AuditingEntityListener.class)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AuthMenuEntity {

    @Id
    @SnowflakeId
    private Long id;

    @Column(nullable = false, unique = true, updatable = false, length = 64)
    private String code;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 8)
    private MenuType type;

    @Column(name = "parent_id")
    private Long parentId;

    @Column(name = "message_key", nullable = false, length = 160)
    private String messageKey;

    @Column(name = "route_name", length = 64)
    private String routeName;

    @Column(name = "permission_code", length = 128)
    private String permissionCode;

    @Column(length = 32)
    private String icon;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @Column(nullable = false)
    private boolean visible;

    @Column(nullable = false)
    private boolean enabled;

    @Version
    @Column(nullable = false)
    private Integer version;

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

    public AuthMenuEntity(MenuDefinition menu, Long parentId) {
        this.code = menu.code();
        update(menu, parentId);
    }

    public void update(MenuDefinition menu, Long parentId) {
        this.type = menu.type();
        this.parentId = parentId;
        this.messageKey = menu.messageKey();
        this.routeName = menu.routeName();
        this.permissionCode = menu.permissionCode();
        this.icon = menu.icon();
        this.sortOrder = menu.sortOrder();
        this.visible = menu.visible();
        this.enabled = menu.enabled();
    }
}
