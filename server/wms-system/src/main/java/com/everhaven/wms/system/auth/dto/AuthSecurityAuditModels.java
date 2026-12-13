package com.everhaven.wms.system.auth.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.time.OffsetDateTime;
import java.util.Map;

/**
 * 管理端授权事件的查询条件和响应。
 */
public final class AuthSecurityAuditModels {

    private AuthSecurityAuditModels() {
    }

    /**
     * 按发生时间及操作者筛选授权历史。
     *
     * @param actorId 操作者账号 ID
     * @param from 包含的起始时间
     * @param to 不包含的结束时间
     */
    public record Filter(@JsonFormat(shape = JsonFormat.Shape.STRING) Long actorId, OffsetDateTime from, OffsetDateTime to) {
    }

    /**
     * 从安全审计存储返回的单条授权记录。
     *
     * @param id 审计记录 ID
     * @param eventType 安全事件类型
     * @param outcome 处理结果
     * @param occurredAt 发生时间
     * @param actorSubject 操作者标识
     * @param targetType 授权操作对象类型
     * @param targetId 授权操作对象 ID
     * @param requestId 请求关联标识
     * @param details 权限差异或其他白名单上下文
     * @param actorUsername 已记录的操作者账号所对应的登录名
     * @param targetLabel 对象当前可查询名称，缺失时保留原对象标识
     * @param roleLabel 授撤角色的当前名称
     * @param sessionId 指定撤销所对应的会话标识
     */
    public record Entry(String id, String eventType, String outcome, OffsetDateTime occurredAt,
                        String actorSubject, String targetType, String targetId, String requestId,
                        Map<String, Object> details, String actorUsername, String targetLabel,
                        String roleLabel, String sessionId) {
    }
}
