package com.everhaven.wms.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;

/**
 * 校验部署提供的数据库账号和密码，避免使用空值连接数据库。
 */
@Configuration(proxyBeanMethods = false)
class DatabaseCredentialConfig {

    DatabaseCredentialConfig(Environment environment) {
        String username = environment.getRequiredProperty("spring.datasource.username");
        String password = environment.getRequiredProperty("spring.datasource.password");
        if (username.isBlank() || password.isBlank()) {
            throw new IllegalArgumentException("必须显式配置数据库账号和密码");
        }
    }
}
