package com.everhaven.wms.config;

import com.everhaven.wms.system.auth.service.AuthSessionCleanup;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;

/**
 * 由 Web 服务按固定间隔触发小批量的认证状态清理。
 */
@Configuration(proxyBeanMethods = false)
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@EnableScheduling
class AuthCleanupSchedule {

    private final AuthSessionCleanup cleanup;
    private final int batchSize;
    private final long graceHours;

    AuthCleanupSchedule(AuthSessionCleanup cleanup,
                        @Value("${wms.auth.cleanup-batch-size:500}") int batchSize,
                        @Value("${wms.auth.cleanup-grace-hours:24}") long graceHours) {
        if (batchSize < 1 || graceHours < 0) {
            throw new IllegalArgumentException("认证清理批次必须为正数、会话清理宽限不能为负数");
        }
        this.cleanup = cleanup;
        this.batchSize = batchSize;
        this.graceHours = graceHours;
    }

    @Scheduled(fixedDelayString = "${wms.auth.cleanup-delay-ms:60000}",
            initialDelayString = "${wms.auth.cleanup-delay-ms:60000}")
    void cleanup() {
        cleanup.cleanup(OffsetDateTime.now(ZoneOffset.UTC).minusHours(graceHours), batchSize);
    }
}
