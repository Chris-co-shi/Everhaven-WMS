package com.everhaven.wms.audit;

import com.everhaven.core.security.CurrentUserProvider;
import com.everhaven.wms.common.security.WmsAuthenticatedUser;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.auditing.DateTimeProvider;
import org.springframework.data.domain.AuditorAware;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;

/**
 * 为接入 JPA 审计的 WMS 实体提供当前用户 ID 和 UTC 时间。
 */
@Configuration(proxyBeanMethods = false)
@EnableJpaAuditing(auditorAwareRef = "wmsAuditorAware", dateTimeProviderRef = "wmsAuditDateTimeProvider")
public class JpaAuditConfig {

    @Bean
    AuditorAware<String> wmsAuditorAware(CurrentUserProvider<WmsAuthenticatedUser> currentUser) {
        return () -> currentUser.find().map(user -> Long.toString(user.userId()));
    }

    @Bean
    DateTimeProvider wmsAuditDateTimeProvider() {
        return () -> Optional.of(OffsetDateTime.now(ZoneOffset.UTC));
    }
}
