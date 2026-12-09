package com.everhaven.wms.system.auth.service;

import com.everhaven.wms.common.security.WmsAuthenticatedUser;
import org.springframework.security.oauth2.jwt.Jwt;

import java.util.Optional;

/**
 * 定义 WMS 访问令牌使用的身份声明并解析其用户与会话标识。
 */
final class WmsTokenClaims {

    static final String SESSION_ID = "sid";

    private WmsTokenClaims() {
    }

    static Optional<WmsAuthenticatedUser> readUser(Jwt jwt) {
        String subject = jwt.getSubject();
        String sessionId = jwt.getClaimAsString(SESSION_ID);
        if (subject == null || sessionId == null) {
            return Optional.empty();
        }
        try {
            return Optional.of(new WmsAuthenticatedUser(Long.parseLong(subject), Long.parseLong(sessionId)));
        } catch (NumberFormatException exception) {
            return Optional.empty();
        }
    }
}
