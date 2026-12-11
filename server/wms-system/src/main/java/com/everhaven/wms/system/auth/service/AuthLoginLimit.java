package com.everhaven.wms.system.auth.service;

import com.everhaven.wms.system.auth.model.LoginAuditContext;
import com.everhaven.wms.system.auth.entity.AuthUserEntity;
import com.everhaven.wms.system.auth.error.AuthRequestErrorCode;
import com.everhaven.wms.system.auth.error.AuthRequestException;
import org.springframework.beans.factory.annotation.Value;
import com.everhaven.wms.system.auth.repository.AuthLoginLimitRepository;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;
import java.util.Optional;

/**
 * 在口令计算前通过 PostgreSQL 占用尝试额度，所有应用实例使用同一窗口。
 */
@Component
class AuthLoginLimit {

    private final AuthLoginLimitRepository windows;
    private final int sourceMax;
    private final int accountMax;
    private final int windowSeconds;

    AuthLoginLimit(AuthLoginLimitRepository windows, @Value("${wms.auth.login-source-max:100}") int sourceMax,
                   @Value("${wms.auth.login-account-max:10}") int accountMax,
                   @Value("${wms.auth.login-window-seconds:300}") int windowSeconds) {
        if (sourceMax < 1 || accountMax < 1 || windowSeconds < 1) {
            throw new IllegalArgumentException("登录限流阈值与窗口必须为正数");
        }
        this.windows = windows;
        this.sourceMax = sourceMax;
        this.accountMax = accountMax;
        this.windowSeconds = windowSeconds;
    }

    Optional<Reservation> reserve(String username, LoginAuditContext context) {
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
        windows.release(reservation.key(), reservation.expiry());
    }

    private Optional<OffsetDateTime> take(String key, int max) {
        return windows.take(key, windowSeconds, max);
    }

    /**
     * 一次认证占用的账号窗口额度，成功时只释放原窗口中的这次占用。
     */
    record Reservation(String key, OffsetDateTime expiry) {
    }
}
