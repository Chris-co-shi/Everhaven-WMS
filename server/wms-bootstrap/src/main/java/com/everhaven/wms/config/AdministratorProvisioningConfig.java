package com.everhaven.wms.config;

import com.everhaven.wms.system.auth.service.AuthAdministratorProvisioning;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnNotWebApplication;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 仅为显式启动的非 Web 运维进程装配管理员开通命令。
 */
@Configuration(proxyBeanMethods = false)
@ConditionalOnNotWebApplication
@ConditionalOnProperty(name = "wms.auth.provision-admin", havingValue = "true")
class AdministratorProvisioningConfig {

    @Bean
    ApplicationRunner provisionAdministrator(AuthAdministratorProvisioning provisioning,
            @Value("${WMS_BOOTSTRAP_ADMIN_USERNAME}") String username,
            @Value("${WMS_BOOTSTRAP_ADMIN_DISPLAY_NAME}") String displayName,
            @Value("${WMS_BOOTSTRAP_ADMIN_TEMPORARY_PASSWORD}") String password,
            @Value("${wms.auth.temporary-password-minutes:1440}") long temporaryMinutes) {
        return args -> provisioning.provision(username, displayName, password, temporaryMinutes);
    }
}
