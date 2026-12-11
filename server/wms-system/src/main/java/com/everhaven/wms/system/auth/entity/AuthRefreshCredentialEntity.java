package com.everhaven.wms.system.auth.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PostLoad;
import jakarta.persistence.PostPersist;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import org.springframework.data.domain.Persistable;

import java.time.OffsetDateTime;
import java.util.Objects;

/**
 * 保存随机刷新凭据的 SHA-256 摘要、所属会话及消费时间，不保存原始凭据。
 * 消费必须在所属会话写锁覆盖的事务内完成；历史摘要保留用于重放检测。
 */
@Getter
@Entity
@Table(name = "auth_refresh_credential")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class AuthRefreshCredentialEntity implements Persistable<String> {
    @Id
    @JdbcTypeCode(SqlTypes.CHAR)
    @Column(name = "digest", nullable = false, length = 64, updatable = false)
    private String digest;

    @Column(name = "session_id", nullable = false, updatable = false)
    private Long sessionId;

    @Column(name = "consumed_at")
    private OffsetDateTime consumedAt;

    @Transient
    private boolean newEntity = true;

    public AuthRefreshCredentialEntity(String digest, Long sessionId) {
        this.digest = Objects.requireNonNull(digest);
        this.sessionId = Objects.requireNonNull(sessionId);
    }

    @Override
    public String getId() {
        return digest;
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

    /** 调用方持有会话写锁，消费状态不可逆。 */
    public void consume(OffsetDateTime now) {
        if (consumedAt != null) {
            throw new IllegalStateException("刷新凭据已消费");
        }
        consumedAt = Objects.requireNonNull(now);
    }
}
