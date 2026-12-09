package com.everhaven.wms;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 启动 WMS 服务端的 Spring Boot 应用。
 * 以 WMS 根包为组件扫描入口，装配系统、主数据及其他业务模块。
 *
 * @author 史偕成
 * @date 2026/12/04 08:49
 */
@SpringBootApplication
public class Application {

    static void main(String[] args) {
        SpringApplication.run(Application.class, args);
    }
}
