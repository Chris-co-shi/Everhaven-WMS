package com.everhaven.wms.config;

import cn.hutool.core.lang.Snowflake;
import cn.hutool.core.util.IdUtil;
import com.everhaven.i18n.resolver.I18nMessageResolver;
import com.everhaven.i18n.resolver.StoreI18nMessageResolver;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * @author 史偕成
 * @date 2026/12/05 13:41
 **/
@Configuration
public class WmsConfig {

    @Bean
    public Snowflake snowflake(
            @Value("${wms.id.worker-id}") long workerId,
            @Value("${wms.id.data-center-id}") long dataCenterId
    ) {
        return IdUtil.getSnowflake(workerId, dataCenterId);
    }


//    @Bean
//    public I18nMessageResolver resolver() {
//        return new StoreI18nMessageResolver();
//    }
}
