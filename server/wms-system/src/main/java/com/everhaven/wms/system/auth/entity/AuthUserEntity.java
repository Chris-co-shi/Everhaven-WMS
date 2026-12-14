package com.everhaven.wms.system.auth.entity;

import com.everhaven.wms.common.id.SnowflakeId;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.util.Locale;
import java.util.Objects;

/**
 * WMS 账号聚合根，管理启停、显示资料和同生命周期的本地密码凭证。
 * 登录会话有独立生命周期，由应用服务在凭证或账号状态变更时协调撤销。
 */
@Getter
@Entity
@Table(name = "auth_user")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AuthUserEntity {

    public static final int USERNAME_MAX_LENGTH = 64;
    public static final int DISPLAY_NAME_MAX_LENGTH = 128;

    @Id
    @SnowflakeId
    private Long id;

    @Column(nullable = false, unique = true, length = USERNAME_MAX_LENGTH)
    private String username;

    @Column(name = "display_name", nullable = false, length = DISPLAY_NAME_MAX_LENGTH)
    private String displayName;

    @Column(nullable = false)
    private boolean enabled;

    @Column(name = "employee_number", length = 64)
    private String employeeNumber;

    @Column(length = 254)
    private String email;

    @Column(length = 1000)
    private String note;

    @Column(nullable = false)
    private long version;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    @Column(name = "created_by", nullable = false, length = 128)
    private String createdBy;

    @Column(name = "updated_at", nullable = false)
    private OffsetDateTime updatedAt;

    @Column(name = "updated_by", nullable = false, length = 128)
    private String updatedBy;

    @OneToOne(mappedBy = "user", cascade = CascadeType.PERSIST)
    private AuthUserCredentialEntity credential;

    public static AuthUserEntity create(
            String username, String displayName, String passwordHash, boolean temporary, OffsetDateTime now, String actor) {
        var user = new AuthUserEntity();
        user.username = username;
        user.displayName = displayName;
        user.enabled = true;
        user.createdAt = now;
        user.createdBy = actor;
        user.updatedAt = now;
        user.updatedBy = actor;
        user.credential = new AuthUserCredentialEntity(user, passwordHash, now, temporary);
        return user;
    }

    public static String normalizeUsername(String username) {
        return username == null ? "" : username.strip().toLowerCase(Locale.ROOT);
    }

    /** 判断本地账号是否已具备正常认证资格。 */
    public boolean canSignIn() {
        return enabled && credential != null && !credential.isMustChangePassword();
    }

    public boolean updateDisplayName(String displayName, OffsetDateTime now, String actor) {
        if (this.displayName.equals(displayName)) {
            return false;
        }
        this.displayName = displayName;
        touch(now, actor);
        return true;
    }

    /** 在持有账号写锁时更新管理资料，只推进实际变更的版本。 */
    public boolean updateProfile(String name, String employeeNumber, String email, String note,
                                 OffsetDateTime now, String actor) {
        if (displayName.equals(name) && Objects.equals(this.employeeNumber, employeeNumber)
                && Objects.equals(this.email, email) && Objects.equals(this.note, note)) {
            return false;
        }
        displayName = name;
        this.employeeNumber = employeeNumber;
        this.email = email;
        this.note = note;
        touch(now, actor);
        return true;
    }

    public boolean setEnabled(boolean enabled, OffsetDateTime now, String actor) {
        if (this.enabled == enabled) {
            return false;
        }
        this.enabled = enabled;
        touch(now, actor);
        return true;
    }

    public void resetPassword(String passwordHash, boolean mustChangePassword, OffsetDateTime now, String actor) {
        if (credential == null) {
            credential = new AuthUserCredentialEntity(this, passwordHash, now, mustChangePassword);
        } else {
            credential.replacePassword(passwordHash, now, mustChangePassword);
        }
        touch(now, actor);
    }

    private void touch(OffsetDateTime now, String actor) {
        version++;
        updatedAt = now;
        updatedBy = actor;
    }
}
