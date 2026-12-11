package com.everhaven.wms.system.auth.entity;

import jakarta.persistence.Column;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;

/**
 * 用户的全局角色授予记录，保留授权人及数据库记录的授权时间。
 * 授予采用原子插入，重复请求不改写既有记录；不级联维护账号或角色。
 */
@Entity
@Table(name = "auth_user_role")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AuthUserRoleEntity {
    @EmbeddedId
    private AuthUserRoleId id;

    @Column(nullable = false, length = 16)
    private String scope;

    @Column(name = "granted_at", nullable = false, updatable = false)
    private OffsetDateTime grantedAt;

    @Column(name = "granted_by", nullable = false, length = 128, updatable = false)
    private String grantedBy;
}
