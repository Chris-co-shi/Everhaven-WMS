package com.everhaven.wms.web;

import com.everhaven.wms.common.web.RequestCorrelation;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerMapping;

import java.io.IOException;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * 在认证之前建立请求关联信息，供响应、应用日志和安全审计共享。
 */
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
@Slf4j(topic = "com.everhaven.wms.http.access")
public class RequestCorrelationFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String previousId = RequestCorrelation.currentId();
        String requestId = UUID.randomUUID().toString();
        MDC.put(RequestCorrelation.MDC_KEY, requestId);
        try {
            response.setHeader(RequestCorrelation.HEADER, requestId);
            long startedAt = System.nanoTime();
            chain.doFilter(request, response);

            String route = Objects.toString(request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE), "-");
            log.debug("HTTP {} {} status={} durationMs={}", request.getMethod(), route, response.getStatus(),
                    TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startedAt));
        } finally {
            if (previousId == null) {
                MDC.remove(RequestCorrelation.MDC_KEY);
            } else {
                MDC.put(RequestCorrelation.MDC_KEY, previousId);
            }
        }
    }
}
