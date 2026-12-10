package com.everhaven.wms.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.NonNull;
import org.springframework.security.web.util.matcher.RequestMatcher;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * 保护使用浏览器 Cookie 的认证写操作。自定义头触发跨源预检，应用不允许跨源 CORS。
 * 浏览器提供 Fetch Metadata 时同时校验来源，非浏览器客户端同样必须显式发送该头。
 */
@RequiredArgsConstructor
final class WebSessionCsrfFilter extends OncePerRequestFilter {

    private final RequestMatcher cookieRoutes;

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !cookieRoutes.matches(request);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, @NonNull HttpServletResponse response, @NonNull FilterChain chain)
            throws IOException, ServletException {
        String fetchSite = request.getHeader("Sec-Fetch-Site");
        if (!"1".equals(request.getHeader("X-WMS-CSRF")) || (fetchSite != null && !"same-origin".equals(fetchSite))) {
            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        chain.doFilter(request, response);
    }
}
