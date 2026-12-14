package com.everhaven.wms.system.auth.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

/** 管理端会话查询与撤销的 HTTP 数据契约，会话标识以字符串传输。 */
public final class AuthManagementSessionModels {
    private AuthManagementSessionModels() {
    }

    /** 基于到期时间与撤销状态计算的会话状态。 */
    public enum Status {
        ACTIVE, ENDED, EXPIRED
    }

    /** @param status 可选的会话状态过滤 */
    public record Filter(Status status) {
    }

    /**
     * @param id 会话标识
     * @param createdAt 会话创建时间
     * @param expiresAt 会话绝对到期时间
     * @param revokedAt 实际结束时间，未撤销时为空
     * @param status 按查询时刻计算的状态
     * @param loginIp 登录时可信请求入口采集的来源地址，可空
     * @param loginUserAgent 登录时客户端声明的 User-Agent，可空
     */
    public record Session(String id, OffsetDateTime createdAt, OffsetDateTime expiresAt,
                          OffsetDateTime revokedAt, Status status, String loginIp, String loginUserAgent) {
    }

    /** @param reason 管理员填写的撤销原因 */
    public record Revoke(String reason) {
    }

    /**
     * @param commandId 客户端提交前生成的命令标识，超时后沿用同一标识核对
     * @param reason 管理员填写的撤销原因
     */
    public record RevokeAll(UUID commandId, String reason) {
    }

    /**
     * @param revokedCount 本次命令实际终止的会话数
     * @param recordedAt 操作时刻，全撤重试返回第一次提交的时刻
     */
    public record Revocation(int revokedCount, OffsetDateTime recordedAt) {
    }
}
