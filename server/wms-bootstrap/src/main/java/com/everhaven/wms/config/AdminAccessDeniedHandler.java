package com.everhaven.wms.config;

import com.everhaven.wms.system.auth.service.AuthSecurityAuditService;
import com.everhaven.wms.common.security.WmsAuthenticatedUser;
import com.everhaven.core.security.CurrentUserProvider;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.oauth2.server.resource.web.access.BearerTokenAccessDeniedHandler;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;
import org.springframework.transaction.TransactionException;
import org.springframework.web.servlet.HandlerMapping;

import java.io.IOException;
import java.util.Set;

/**
 * 审计已识别的管理写操作拒绝，保留资源服务器的标准 403 响应。
 */
@Component
@RequiredArgsConstructor
@Slf4j
class AdminAccessDeniedHandler implements AccessDeniedHandler {

    private static final Set<String> MUTATING_METHODS = Set.of("POST", "PUT", "DELETE", "PATCH");
    private final AuthSecurityAuditService audit;
    private final CurrentUserProvider<WmsAuthenticatedUser> currentUser;
    private final BearerTokenAccessDeniedHandler delegate = new BearerTokenAccessDeniedHandler();

    @Override
    public void handle(HttpServletRequest request, HttpServletResponse response, AccessDeniedException denied)
            throws IOException, ServletException {
        Object pattern = request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
        if (pattern != null && MUTATING_METHODS.contains(request.getMethod())) {
            String route = pattern.toString();
            if (route.startsWith("/auth/admin/") && !route.endsWith("/page")) {
                try {
                    currentUser.find().ifPresent(user ->
                            audit.recordDenied(Long.toString(user.userId()), request.getMethod(), route));
                } catch (DataAccessException | TransactionException failure) {
                    log.error("管理操作拒绝事件写入失败，方法={} 路由={}", request.getMethod(), route, failure);
                }
            }
        }
        delegate.handle(request, response, denied);
    }
}
