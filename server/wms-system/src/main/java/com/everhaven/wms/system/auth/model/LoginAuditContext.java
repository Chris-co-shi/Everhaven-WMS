package com.everhaven.wms.system.auth.model;

import java.net.InetAddress;

/**
 * 受信任请求入口采集的认证审计上下文，不作为 HTTP 输入或输出 DTO。
 *
 * @param sourceIp Servlet 提供的来源 IP
 * @param userAgent 客户端声明的 User-Agent
 * @param requestId 已有链路标识，可为空
 */
public record LoginAuditContext(InetAddress sourceIp, String userAgent, String requestId) {}
