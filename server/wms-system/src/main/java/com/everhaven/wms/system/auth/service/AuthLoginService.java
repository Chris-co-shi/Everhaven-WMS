package com.everhaven.wms.system.auth.service;

import com.everhaven.wms.system.auth.model.LoginAuditContext;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * 编排密码登录，凭证被拒绝时在认证事务结束后追加失败审计。
 */
@Service
@RequiredArgsConstructor
public class AuthLoginService {

    private final AuthSessionService sessions;
    private final AuthLoginAuditService audit;
    private final AuthLoginLimit limit;
    private final TransactionTemplate transactions;
    private final AuthAccountService accounts;

    public AuthSessionService.IssuedSession login(String username, String password, String previousCookie, LoginAuditContext context) {
        var reservation = limit.reserve(username, context);
        try {
            return transactions.execute(status -> {
                var response = sessions.login(username, password, context);
                if (previousCookie != null) {
                    sessions.logout(previousCookie, context);
                }
                reservation.ifPresent(limit::release);
                return response;
            });
        } catch (BadCredentialsException failure) {
            audit.recordFailure(username, context);
            throw failure;
        }
    }

    public void completePasswordChange(String username, String temporaryPassword, String newPassword, LoginAuditContext context) {
        var reservation = limit.reserve(username, context);
        transactions.executeWithoutResult(status -> {
            accounts.completePasswordChange(username, temporaryPassword, newPassword);
            reservation.ifPresent(limit::release);
        });
    }
}
