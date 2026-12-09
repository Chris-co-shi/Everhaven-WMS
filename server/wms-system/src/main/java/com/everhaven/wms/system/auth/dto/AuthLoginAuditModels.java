package com.everhaven.wms.system.auth.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.net.InetAddress;
import java.time.OffsetDateTime;

/**
 * 描述登录审计的请求上下文、查询条件和历史记录。
 */
public final class AuthLoginAuditModels {

    private AuthLoginAuditModels() {
    }

    /**
     * 请求入口采集的网络与关联信息。
     *
     * @param sourceIp Servlet 提供的来源 IP
     * @param userAgent 客户端声明的 User-Agent
     * @param requestId 已有链路标识，可为空
     */
    public record Context(InetAddress sourceIp, String userAgent, String requestId) {
    }

    /**
     * 管理员查询登录和退出历史时可指定的条件。
     *
     * @param userId 用户 ID
     * @param username 精确匹配事件发生时的登录名
     * @param from 起始时间，包含端点
     * @param to 结束时间，不包含端点
     * @param outcome 执行结果，可选 SUCCESS 或 FAILURE
     */
    public record Filter(@JsonFormat(shape = JsonFormat.Shape.STRING) Long userId, String username, OffsetDateTime from, OffsetDateTime to, String outcome) {
    }

    /**
     * 按安全事件快照返回的登录历史，不依赖当前账号或会话记录。
     *
     * @param id 事件 ID
     * @param eventType 登录成功、登录失败或退出
     * @param outcome 执行结果
     * @param occurredAt 事件发生时间
     * @param userId 已识别的目标用户 ID，可为空
     * @param username 当时的登录名，可为空
     * @param sessionId 关联会话 ID，可为空
     * @param sourceIp 请求来源 IP
     * @param userAgent 客户端声明的 User-Agent
     * @param requestId 请求链路标识，可为空
     */
    public record Entry(
            String id, String eventType, String outcome, OffsetDateTime occurredAt, String userId, String username,
            String sessionId, String sourceIp, String userAgent, String requestId) {
    }
}
