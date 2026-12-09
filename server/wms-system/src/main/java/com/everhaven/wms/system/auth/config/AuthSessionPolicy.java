package com.everhaven.wms.system.auth.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

/**
 * 绑定部署环境的会话签发策略，启动时校验签发方、受众和期限。
 *
 * @param issuer 本地 JWT 签发方标识
 * @param audience WMS 服务端的受众标识
 * @param accessTokenMinutes 新签发访问令牌的有效分钟数
 * @param sessionHours 新建会话的绝对有效小时数
 */
@ConfigurationProperties("wms.auth")
public record AuthSessionPolicy(String issuer, String audience, long accessTokenMinutes, long sessionHours) {

    public AuthSessionPolicy {
        if (issuer == null || issuer.isBlank() || audience == null || audience.isBlank()
                || accessTokenMinutes <= 0 || sessionHours <= 0
                || Duration.ofMinutes(accessTokenMinutes).compareTo(Duration.ofHours(sessionHours)) > 0) {
            throw new IllegalArgumentException("WMS JWT 签发方、受众或令牌期限配置无效");
        }
    }

    public Duration accessTokenTtl() {
        return Duration.ofMinutes(accessTokenMinutes);
    }

    public Duration sessionTtl() {
        return Duration.ofHours(sessionHours);
    }
}
