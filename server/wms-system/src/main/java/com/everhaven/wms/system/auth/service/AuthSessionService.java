package com.everhaven.wms.system.auth.service;

import com.everhaven.wms.system.auth.config.AuthSessionPolicy;
import com.everhaven.wms.system.auth.dto.AuthLoginAuditModels.Context;
import com.everhaven.wms.system.auth.dto.AuthLoginResponse;
import com.everhaven.wms.system.auth.dto.AuthAuditActor;
import com.everhaven.wms.system.auth.entity.AuthAuditEventEntity;
import com.everhaven.wms.system.auth.entity.AuthSessionEntity;
import com.everhaven.wms.system.auth.entity.AuthRefreshCredentialEntity;
import com.everhaven.wms.system.auth.error.AuthRequestErrorCode;
import com.everhaven.wms.system.auth.repository.AuthAuditEventRepository;
import com.everhaven.wms.system.auth.repository.AuthRefreshCredentialRepository;
import com.everhaven.wms.system.auth.repository.AuthSessionRepository;
import com.everhaven.wms.system.auth.repository.AuthUserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimNames;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;

/**
 * 完成密码登录、JWT 签发和当前会话撤销，并提供请求认证时的服务端会话校验。
 */
@Service
@RequiredArgsConstructor
public class AuthSessionService {

    private static final OAuth2Error INVALID_TOKEN = new OAuth2Error("invalid_token");
    private static final SecureRandom RANDOM = new SecureRandom();

    private final AuthenticationManager authenticationManager;
    private final AuthSessionRepository sessions;
    private final JwtEncoder encoder;
    private final AuthSessionPolicy policy;
    private final AuthAuditEventRepository audit;
    private final AuthUserRepository users;
    private final AuthRefreshCredentialRepository refreshCredentials;

    /**
     * 在同一事务内锁定并认证账号、保存会话和登录审计。事务提交后返回令牌。
     * 同一账号的停用、修改密码等写入也应先取得相同的账号锁。
     */
    @Transactional
    public IssuedSession login(String username, String password, Context context) {
        var account = AuthUserDetailsService.authenticate(authenticationManager, username, password);
        if (!account.canSignIn()) {
            throw invalidCredentials();
        }

        Instant now = Instant.now();
        var session = sessions.save(new AuthSessionEntity(account.userId(), asUtc(now), asUtc(now.plus(policy.sessionTtl()))));
        audit.save(AuthAuditEventEntity.loginSucceeded(account.userId(), account.getUsername(), session.getId(),
                context, asUtc(now)));
        return issue(session, now);
    }

    /**
     * 锁定原会话后重读凭据。确认重放时提交撤销，由 HTTP 层在提交后返回认证失败。
     */
    @Transactional
    public Optional<IssuedSession> refresh(String token, Context context) {
        if (token == null || token.length() != 43) {
            return Optional.empty();
        }
        String digest = digest(token);
        var candidate = refreshCredentials.findSessionId(digest);
        if (candidate.isEmpty()) {
            return Optional.empty();
        }
        var locked = sessions.findForUpdate(candidate.get());
        Instant now = Instant.now();
        if (locked.isEmpty() || !sessions.isActive(locked.get().getId(), locked.get().getUserId(), asUtc(now))) {
            return Optional.empty();
        }
        var session = locked.get();
        // 会话锁前只读取标量，锁后才加载凭据，防止一级缓存掩盖已提交的消费状态。
        var credential = refreshCredentials.findById(digest).orElse(null);
        if (credential == null || !session.getId().equals(credential.getSessionId())) {
            return Optional.empty();
        }
        if (credential.getConsumedAt() != null) {
            session.setRevokedAt(asUtc(now));
            session.setRevokedBy(session.getUserId().toString());
            session.setRevokeReason("REFRESH_REPLAY");
            audit.save(AuthAuditEventEntity.accountSuccess("SESSION_REFRESH_REVOKED", session.getUserId(),
                    new AuthAuditActor(session.getUserId().toString(), context.requestId()), asUtc(now)));
            return Optional.empty();
        }
        credential.consume(asUtc(now));
        // Hibernate 可能先执行 INSERT 再 UPDATE；必须先释放未消费凭据的部分唯一索引。
        refreshCredentials.flush();
        return Optional.of(issue(session, now));
    }

    private IssuedSession issue(AuthSessionEntity session, Instant now) {
        Instant tokenExpiresAt = now.plus(policy.accessTokenTtl());
        if (session.getExpiresAt().toInstant().isBefore(tokenExpiresAt)) {
            tokenExpiresAt = session.getExpiresAt().toInstant();
        }
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String refresh = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        refreshCredentials.save(new AuthRefreshCredentialEntity(digest(refresh), session.getId()));
        var claims = JwtClaimsSet.builder()
                .issuer(policy.issuer())
                .audience(List.of(policy.audience()))
                .subject(session.getUserId().toString())
                .id(UUID.randomUUID().toString())
                .claim(WmsTokenClaims.SESSION_ID, session.getId().toString())
                .issuedAt(now)
                .expiresAt(tokenExpiresAt)
                .build();
        var header = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        var access = new AuthLoginResponse(token, "Bearer", Duration.between(now, tokenExpiresAt).toSeconds());
        return new IssuedSession(access, refresh, session.getExpiresAt().toInstant());
    }

    /**
     * 供受信任的 HTTP 适配器分别发送短期访问令牌和刷新凭据。
     *
     * @param access 对 Web 可见的令牌信息
     * @param refreshToken 仅通过 HttpOnly Cookie 交付的凭据
     * @param sessionExpiresAt 会话绝对到期时间
     */
    public record IssuedSession(AuthLoginResponse access, String refreshToken, Instant sessionExpiresAt) {
        @Override
        public String toString() {
            return "IssuedSession[credentials redacted]";
        }
    }

    private static String digest(String token) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException failure) {
            throw new IllegalStateException("当前 Java 环境缺少 SHA-256", failure);
        }
    }

    /**
     * 凭本浏览器会话的刷新凭据撤销会话，即使访问令牌已到期。
     * 已轮换的凭据也只能结束其原会话，已撤销的会话允许重复退出。
     */
    @Transactional
    public boolean logout(String token, Context context) {
        if (token == null || token.length() != 43) {
            return false;
        }
        var session = refreshCredentials.findSessionId(digest(token)).flatMap(sessions::findForUpdate);
        if (session.isEmpty()) {
            return false;
        }
        var identity = session.get();
        var now = asUtc(Instant.now());
        if (sessions.revokeOnLogout(identity.getId(), identity.getUserId(), identity.getUserId().toString(), now) == 1) {
            String username = users.findUsernameById(identity.getUserId()).orElse(null);
            audit.save(AuthAuditEventEntity.logoutSucceeded(
                    identity.getUserId(), username, identity.getId(), context, now));
        }
        return true;
    }

    /**
     * 在签名和时间校验之后检查本应用的令牌声明与数据库中的当前会话。
     */
    @Transactional(readOnly = true)
    public OAuth2TokenValidatorResult validateAccessToken(Jwt jwt) {
        Instant now = Instant.now();
        if (jwt.getExpiresAt() == null || !jwt.getExpiresAt().isAfter(now)
                || !policy.issuer().equals(jwt.getClaimAsString(JwtClaimNames.ISS))) {
            return OAuth2TokenValidatorResult.failure(INVALID_TOKEN);
        }
        List<String> audiences = jwt.getAudience();
        if (audiences == null || !audiences.contains(policy.audience())) {
            return OAuth2TokenValidatorResult.failure(INVALID_TOKEN);
        }
        var identity = WmsTokenClaims.readUser(jwt);
        if (identity.isEmpty()) {
            return OAuth2TokenValidatorResult.failure(INVALID_TOKEN);
        }
        var session = identity.get();
        if (sessions.isActive(session.sessionId(), session.userId(), asUtc(now))) {
            return OAuth2TokenValidatorResult.success();
        }
        return OAuth2TokenValidatorResult.failure(INVALID_TOKEN);
    }

    private static BadCredentialsException invalidCredentials() {
        return new BadCredentialsException(AuthRequestErrorCode.INVALID_CREDENTIALS.code());
    }

    private static OffsetDateTime asUtc(Instant instant) {
        return instant.atOffset(ZoneOffset.UTC);
    }
}
