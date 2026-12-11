package com.everhaven.wms.system.auth.controller;

import com.everhaven.core.entity.Result;
import com.everhaven.wms.common.web.RequestCorrelation;
import com.everhaven.wms.system.auth.dto.AuthCurrentUserView;
import com.everhaven.wms.system.auth.model.LoginAuditContext;
import com.everhaven.wms.system.auth.dto.AuthLoginRequest;
import com.everhaven.wms.system.auth.dto.AuthLoginResponse;
import com.everhaven.wms.system.auth.error.AuthRequestErrorCode;
import com.everhaven.wms.system.auth.error.AuthRequestException;
import com.everhaven.wms.system.auth.service.AuthCurrentUserService;
import com.everhaven.wms.system.auth.service.AuthLoginService;
import com.everhaven.wms.system.auth.service.AuthSessionService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.InetAddress;
import java.time.Duration;
import java.time.Instant;

/**
 * 提供 WMS 本地密码登录和当前会话退出的 HTTP 入口。
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/auth")
public class AuthController {

    private static final String COOKIE = "WMS_REFRESH";

    private final Environment environment;
    private final AuthCurrentUserService currentUser;
    private final AuthLoginService loginService;
    private final AuthSessionService sessions;

    @Value("${wms.auth.cookie-secure:true}")
    private boolean secureCookie;

    @Value("${wms.auth.cookie-path:/api/auth}")
    private String cookiePath;

    @GetMapping("/me")
    public Result<AuthCurrentUserView> me() {
        return Result.success(currentUser.currentUser());
    }

    @PostMapping("/login")
    public ResponseEntity<Result<AuthLoginResponse>> login(
            @RequestBody AuthLoginRequest request, @CookieValue(name = COOKIE, required = false) String previous,
            HttpServletRequest httpRequest) {
        return issued(loginService.login(request.username(), request.password(), previous, auditContext(httpRequest)));
    }

    @PostMapping("/refresh")
    public ResponseEntity<Result<AuthLoginResponse>> refresh(
            @CookieValue(name = COOKIE, required = false) String token, HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {
        var session = sessions.refresh(token, auditContext(httpRequest))
                .orElseThrow(() -> invalidCookie(httpResponse));
        return issued(session);
    }

    private ResponseEntity<Result<AuthLoginResponse>> issued(AuthSessionService.IssuedSession session) {
        Duration remaining = Duration.between(Instant.now(), session.sessionExpiresAt());
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .header(HttpHeaders.SET_COOKIE, cookie(session.refreshToken(), remaining.isNegative() ? Duration.ZERO : remaining))
                .body(Result.success(session.access()));
    }

    private String cookie(String value, Duration maxAge) {
        return ResponseCookie.from(COOKIE, value).path(cookiePath).secure(secureCookie || !environment.matchesProfiles("local"))
                .httpOnly(true).sameSite("Strict").maxAge(maxAge).build().toString();
    }

    private AuthRequestException invalidCookie(HttpServletResponse response) {
        response.addHeader(HttpHeaders.SET_COOKIE, cookie("", Duration.ZERO));
        return new AuthRequestException(AuthRequestErrorCode.INVALID_REFRESH_TOKEN);
    }

    @PostMapping("/password/complete")
    public Result<Void> completePasswordChange(@RequestBody CompletePassword request, HttpServletRequest httpRequest) {
        loginService.completePasswordChange(request.username(), request.temporaryPassword(), request.newPassword(),
                auditContext(httpRequest));
        return Result.success();
    }

    /**
     * 提交管理员发放的临时密码以及用户本人设置的新密码。
     */
    public record CompletePassword(String username, String temporaryPassword, String newPassword) {
        @Override
        public String toString() {
            return "CompletePassword[credentials redacted]";
        }
    }

    @PostMapping("/logout")
    public ResponseEntity<Result<Void>> logout(
            @CookieValue(name = COOKIE, required = false) String token, HttpServletRequest httpRequest,
            HttpServletResponse httpResponse) {
        if (!sessions.logout(token, auditContext(httpRequest))) {
            throw invalidCookie(httpResponse);
        }
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
                .header(HttpHeaders.SET_COOKIE, cookie("", Duration.ZERO)).body(Result.success());
    }

    private static LoginAuditContext auditContext(HttpServletRequest request) {
        return new LoginAuditContext(InetAddress.ofLiteral(request.getRemoteAddr()),
                limitCodePoints(request.getHeader(HttpHeaders.USER_AGENT), 512),
                RequestCorrelation.currentId());
    }

    private static String limitCodePoints(String value, int maxLength) {
        if (value == null || value.codePointCount(0, value.length()) <= maxLength) {
            return value;
        }
        return value.substring(0, value.offsetByCodePoints(0, maxLength));
    }
}
