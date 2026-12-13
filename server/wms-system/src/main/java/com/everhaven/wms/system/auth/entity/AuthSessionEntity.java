package com.everhaven.wms.system.auth.entity;

import com.everhaven.wms.common.id.SnowflakeId;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.util.Objects;

/**
 * 保存一次登录建立的服务端会话，以雪花 ID 作为 JWT 的 sid。
 */
@Getter
@Entity
@Table(name = "auth_session")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AuthSessionEntity {

    @Id
    @SnowflakeId
    private Long id;

    @Column(name = "user_id", nullable = false)
    private Long userId;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    @Column(name = "expires_at", nullable = false)
    private OffsetDateTime expiresAt;

    @Column(name = "revoked_at")
    private OffsetDateTime revokedAt;

    @Column(name = "revoked_by", length = 128)
    private String revokedBy;

    @Column(name = "revoke_reason", length = 64)
    private String revokeReason;

    public AuthSessionEntity(Long userId, OffsetDateTime createdAt, OffsetDateTime expiresAt) {
        this.userId = userId;
        this.createdAt = createdAt;
        this.expiresAt = expiresAt;
    }

    /** 在会话写锁内终止尚有效的会话，保留已有的结束时间和原因。 */
    public boolean revokeByAdministrator(String operator, OffsetDateTime now) {
        if (revokedAt != null || !expiresAt.isAfter(now)) {
            return false;
        }
        revokedAt = now;
        revokedBy = operator;
        revokeReason = "ADMIN_REVOKED";
        return true;
    }

    /**
     * 在会话写锁覆盖的事务内记录刷新凭据重放导致的撤销。
     * 已撤销记录不允许覆盖原始撤销信息。
     */
    public void revokeForRefreshReplay(OffsetDateTime now) {
        if (revokedAt != null) {
            throw new IllegalStateException("会话已撤销");
        }
        this.revokedAt = Objects.requireNonNull(now);
        this.revokedBy = userId.toString();
        this.revokeReason = "REFRESH_REPLAY";
    }
}
