package com.everhaven.wms.common.web;

import org.slf4j.MDC;

/**
 * 读取由 HTTP 入口生成的请求关联 ID，供日志和审计使用。
 */
public final class RequestCorrelation {

    public static final String HEADER = "X-Request-Id";
    public static final String MDC_KEY = "requestId";

    private RequestCorrelation() {
    }

    /**
     * 获取当前请求的 ID。非 HTTP 调用可以没有请求 ID。
     */
    public static String currentId() {
        return MDC.get(MDC_KEY);
    }
}
