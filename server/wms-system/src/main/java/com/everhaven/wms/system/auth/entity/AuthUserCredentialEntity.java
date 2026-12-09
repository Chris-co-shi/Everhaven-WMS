package com.everhaven.wms.system.auth.entity;

import jakarta.persistence.Column;
import jakarta.persistence.ConstraintMode;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.ForeignKey;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;

/**
 * 账号聚合内的本地密码凭证，使用所属账号的 ID 作为自身主键。
 * 数据库关联完整性由账号聚合和应用事务维护。
 */
@Entity
@Table(name = "auth_user_credential")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AuthUserCredentialEntity {

    @Id
    @Column(name = "user_id")
    private Long userId;

    @MapsId
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", foreignKey = @ForeignKey(ConstraintMode.NO_CONSTRAINT))
    private AuthUserEntity user;

    @Getter
    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    @Getter
    @Column(name = "password_changed_at", nullable = false)
    private OffsetDateTime passwordChangedAt;

    @Getter
    @Column(name = "must_change_password", nullable = false)
    private boolean mustChangePassword;

    AuthUserCredentialEntity(
            AuthUserEntity user, String passwordHash, OffsetDateTime now, boolean mustChangePassword) {
        this.user = user;
        replacePassword(passwordHash, now, mustChangePassword);
    }

    void replacePassword(String passwordHash, OffsetDateTime now, boolean mustChangePassword) {
        this.passwordHash = passwordHash;
        this.passwordChangedAt = now;
        this.mustChangePassword = mustChangePassword;
    }
}
