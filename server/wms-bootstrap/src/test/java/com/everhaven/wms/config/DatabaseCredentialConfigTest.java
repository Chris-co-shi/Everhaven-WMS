package com.everhaven.wms.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * 验证部署漏配数据库凭据时，凭据检查会阻止上下文启动。
 */
class DatabaseCredentialConfigTest {

    private final ApplicationContextRunner context = new ApplicationContextRunner()
            .withUserConfiguration(DatabaseCredentialConfig.class)
            .withPropertyValues("spring.datasource.username=${wms.test.database.user}",
                    "spring.datasource.password=${wms.test.database.password}");

    @Test
    void requiresBothDatabaseCredentials() {
        context.withPropertyValues("wms.test.database.password=fixture-only")
                .run(it -> assertThat(it).hasFailed());
        context.withPropertyValues("wms.test.database.user=wms-test")
                .run(it -> assertThat(it).hasFailed());
        context.withPropertyValues("wms.test.database.user=wms-test", "wms.test.database.password=fixture-only")
                .run(it -> assertThat(it).hasNotFailed());
    }
}
