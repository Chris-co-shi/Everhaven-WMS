package com.everhaven.wms.config;

import com.everhaven.wms.system.auth.service.AuthAdministratorProvisioning;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnNotWebApplication;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Arrays;

/** 装配非 Web 管理员恢复命令，通过终端读取新管理员的临时密码。 */
@Configuration(proxyBeanMethods = false)
@ConditionalOnNotWebApplication
@ConditionalOnProperty(name = "wms.auth.provision-admin", havingValue = "true")
class AdministratorProvisioningConfig {

    @Bean
    ApplicationRunner provisionAdministrator(AuthAdministratorProvisioning provisioning,
            @Value("${wms.auth.temporary-password-minutes:1440}") long temporaryMinutes) {
        return args -> {
            var identity = args.getNonOptionArgs();
            var console = System.console();
            if (identity.size() != 2 || console == null) {
                throw new IllegalArgumentException("请在终端提供恢复管理员的登录名和显示名");
            }
            char[] password = console.readPassword("请输入恢复管理员的临时密码：");
            if (password == null) {
                throw new IllegalArgumentException("未输入恢复管理员的临时密码");
            }
            try {
                provisioning.provision(identity.get(0), identity.get(1), new String(password), temporaryMinutes);
            } finally {
                Arrays.fill(password, '\0');
            }
        };
    }
}
