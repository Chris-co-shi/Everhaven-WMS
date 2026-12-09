package com.everhaven.wms.system.auth.controller;

import com.everhaven.core.entity.Result;
import com.everhaven.wms.common.web.RequestCorrelation;
import com.everhaven.wms.system.auth.dto.AuthLoginAuditModels.Context;
import com.everhaven.wms.system.auth.dto.AuthLoginRequest;
import com.everhaven.wms.system.auth.dto.AuthLoginResponse;
import com.everhaven.wms.system.auth.error.AuthRequestErrorCode;
import com.everhaven.wms.system.auth.error.AuthRequestException;
import com.everhaven.wms.system.auth.service.AuthLoginService;
import com.everhaven.wms.system.auth.service.AuthSessionService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.net.InetAddress;

/**
 * 提供 WMS 本地密码登录和当前会话退出的 HTTP 入口。
 */
@RestController
@RequiredArgsConstructor
@RequestMapping("/auth")
public class AuthController {

    private final AuthLoginService loginService;
    private final AuthSessionService sessions;

    @PostMapping("/login")
    public Result<AuthLoginResponse> login(@RequestBody AuthLoginRequest request, HttpServletRequest httpRequest) {
        return Result.success(loginService.login(request.username(), request.password(), auditContext(httpRequest)));
    }

    @PostMapping("/refresh")
    public ResponseEntity<Result<AuthLoginResponse>> refresh(
            @RequestBody RefreshRequest request, HttpServletRequest httpRequest) {
        var response = sessions.refresh(request.refreshToken(), auditContext(httpRequest))
                .orElseThrow(() -> new AuthRequestException(AuthRequestErrorCode.INVALID_REFRESH_TOKEN));
        return ResponseEntity.ok().cacheControl(CacheControl.noStore()).body(Result.success(response));
    }

    /**
     * 主动提交绑定当前会话的刷新凭据。
     */
    public record RefreshRequest(String refreshToken) {
        @Override
        public String toString() {
            return "RefreshRequest[credential redacted]";
        }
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
    public Result<Void> logout(@AuthenticationPrincipal Jwt jwt, HttpServletRequest httpRequest) {
        sessions.logout(jwt, auditContext(httpRequest));
        return Result.success();
    }

    private static Context auditContext(HttpServletRequest request) {
        return new Context(InetAddress.ofLiteral(request.getRemoteAddr()),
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
