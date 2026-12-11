package com.everhaven.wms.system.auth.model;

import com.everhaven.wms.common.web.RequestCorrelation;

/**
 * 安全审计所需的操作者信息，从已认证的请求或受信任的内部调用取得。
 *
 * @param subject 操作者的用户 ID 或系统标识
 * @param requestId 服务端请求关联 ID，内部调用可以为空
 */
public record AuthAuditActor(String subject, String requestId) {

    public static AuthAuditActor current(String subject) {
        return new AuthAuditActor(subject, RequestCorrelation.currentId());
    }
}
