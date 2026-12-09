package com.everhaven.wms.system.auth.service;

import com.everhaven.wms.system.auth.dto.AuthLoginAuditModels.Context;
import com.everhaven.wms.system.auth.entity.AuthUserEntity;
import com.everhaven.wms.system.auth.error.AuthRequestErrorCode;
import com.everhaven.wms.system.auth.error.AuthRequestException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;
import java.util.Optional;

/**
 * 在口令计算前通过 PostgreSQL 占用尝试额度，所有应用实例使用同一窗口。
 */
@Component
class AuthLoginLimit {

    private final JdbcClient jdbc;
    private final int sourceMax;
    private final int accountMax;
    private final int windowSeconds;

    AuthLoginLimit(JdbcClient jdbc, @Value("${wms.auth.login-source-max:100}") int sourceMax,
                   @Value("${wms.auth.login-account-max:10}") int accountMax,
                   @Value("${wms.auth.login-window-seconds:300}") int windowSeconds) {
        if (sourceMax < 1 || accountMax < 1 || windowSeconds < 1) {
            throw new IllegalArgumentException("登录限流阈值与窗口必须为正数");
        }
        this.jdbc = jdbc;
        this.sourceMax = sourceMax;
        this.accountMax = accountMax;
        this.windowSeconds = windowSeconds;
    }

    Optional<Reservation> reserve(String username, Context context) {
        if (take("IP:" + context.sourceIp().getHostAddress(), sourceMax).isEmpty()) {
            throw new AuthRequestException(AuthRequestErrorCode.LOGIN_RATE_EXCEEDED);
        }
        String normalized = AuthUserEntity.normalizeUsername(username);
        if (normalized.isEmpty() || normalized.length() > AuthUserEntity.USERNAME_MAX_LENGTH) {
            return Optional.empty();
        }
        String key = "USER:" + normalized;
        var expiry = take(key, accountMax)
                .orElseThrow(() -> new BadCredentialsException(AuthRequestErrorCode.INVALID_CREDENTIALS.code()));
        return Optional.of(new Reservation(key, expiry));
    }

    void release(Reservation reservation) {
        jdbc.sql("""
                update auth_login_limit set attempts = attempts - 1
                where bucket_key = :key and expires_at = :expiry and attempts > 0
                """).param("key", reservation.key()).param("expiry", reservation.expiry()).update();
    }

    private Optional<OffsetDateTime> take(String key, int max) {
        return jdbc.sql("""
                insert into auth_login_limit as current (bucket_key, expires_at, attempts)
                values (:key, statement_timestamp() + :seconds * interval '1 second', 1)
                on conflict (bucket_key) do update set
                    expires_at = case when current.expires_at <= statement_timestamp()
                                      then excluded.expires_at else current.expires_at end,
                    attempts = case when current.expires_at <= statement_timestamp()
                                    then 1 else current.attempts + 1 end
                where current.expires_at <= statement_timestamp() or current.attempts < :max
                returning expires_at
                """).param("key", key).param("seconds", windowSeconds).param("max", max)
                .query(OffsetDateTime.class).optional();
    }

    /**
     * 一次认证占用的账号窗口额度，成功时只释放原窗口中的这次占用。
     */
    record Reservation(String key, OffsetDateTime expiry) {
    }
}
