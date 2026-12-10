package com.everhaven.wms.config;

import cn.hutool.core.lang.Snowflake;
import cn.hutool.core.util.IdUtil;
import com.everhaven.i18n.management.I18nManagementService;
import com.everhaven.i18n.resolver.I18nMessageResolver;
import com.everhaven.i18n.resolver.StoreI18nMessageResolver;
import com.everhaven.i18n.runtime.I18nLocalePolicy;
import com.everhaven.i18n.runtime.I18nRuntimeService;
import com.everhaven.i18n.transaction.I18nUnitOfWork;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.DelegatingPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.crypto.password.Pbkdf2PasswordEncoder;

import tools.jackson.core.JsonGenerator;
import tools.jackson.databind.JacksonModule;
import tools.jackson.databind.SerializationContext;
import tools.jackson.databind.ValueSerializer;
import tools.jackson.databind.module.SimpleModule;

import java.math.BigDecimal;
import java.util.Map;

/**
 * 装配 WMS 多个模块共用的基础组件。
 * 根据部署配置创建雪花 ID 生成器，把持久化工作单元和语言策略接入 Framework 的消息解析与管理服务，
 * 并将已提交的国际化变更交给 Spring 应用事件。
 *
 * @author 史偕成
 * @date 2026/12/05 13:41
 */
@Configuration
public class WmsConfig {
    /** JSON 数量按十进制原文传输，保留小数位并避免科学计数法。 */
    @Bean
    JacksonModule decimalStrings() {
        return new SimpleModule("WmsDecimalStrings").addSerializer(BigDecimal.class, new ValueSerializer<>() {
            @Override
            public void serialize(BigDecimal value, JsonGenerator output, SerializationContext context) {
                output.writeString(value.toPlainString());
            }
        });
    }

    private static final String PBKDF2_V1 = "pbkdf2-wms-v1";
    /**
     * 根据部署分配的节点编号创建 WMS 共享的雪花 ID 生成器。
     *
     * @param workerId 当前节点的工作编号
     * @param dataCenterId 当前节点所属数据中心编号
     * @return Hibernate 主键生成和业务存储共用的生成器
     */
    @Bean
    public Snowflake snowflake(
            @Value("${wms.id.worker-id}") long workerId,
            @Value("${wms.id.data-center-id}") long dataCenterId
    ) {
        return IdUtil.getSnowflake(workerId, dataCenterId);
    }

    /**
     * 装配面向 WMS 运行时的数据库消息解析器。
     *
     * @param unitOfWork 提供一致性读取的工作单元
     * @param localePolicy WMS 支持语言与默认语言策略
     * @return 根据消息键及请求语言解析文案的解析器
     */
    @Bean
    public I18nMessageResolver i18nMessageResolver(
            I18nUnitOfWork unitOfWork,
            I18nLocalePolicy localePolicy) {
        return new StoreI18nMessageResolver(unitOfWork, localePolicy);
    }

    /** 装配 Framework 的运行时 Bundle 构建器。 */
    @Bean
    I18nRuntimeService i18nRuntimeService(I18nUnitOfWork work, I18nLocalePolicy locales) {
        return new I18nRuntimeService(work, locales);
    }

    /**
     * 装配 Framework 国际化管理服务并接入 WMS 应用事件。
     *
     * @param unitOfWork 负责聚合读写事务和提交后回调
     * @param localePolicy 负责验证目标语言和解析默认语言
     * @param events 分发已提交的国际化变更事件
     * @return WMS Controller 可调用的国际化管理服务
     */
    @Bean
    public I18nManagementService i18nManagementService(
            I18nUnitOfWork unitOfWork, I18nLocalePolicy localePolicy, ApplicationEventPublisher events) {
        return new I18nManagementService(unitOfWork, localePolicy, events::publishEvent);
    }



    /**
     * 注册 WMS 已发布的密码哈希格式，并从部署配置选择新密码的编码格式。
     * 已有哈希按其内嵌前缀匹配，修改编码默认值不影响旧格式的读取。
     */
    @Bean
    PasswordEncoder passwordEncoder(@Value("${wms.auth.password.encoding-id:" + PBKDF2_V1 + "}") String encodingId) {
        // v1 对应固定的算法参数。修改参数时注册新 ID，确保历史哈希仍能验证。
        var pbkdf2 = new Pbkdf2PasswordEncoder("", 16, 600000,
                Pbkdf2PasswordEncoder.SecretKeyFactoryAlgorithm.PBKDF2WithHmacSHA256);
        return new DelegatingPasswordEncoder(encodingId, Map.of(PBKDF2_V1, pbkdf2));
    }
}
