package com.bingge.admin;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * binggeAdmin 可运行装配入口（须从本模块启动以加载各业务 module 依赖）。
 * <p>AI-GENERATED (Cursor)</p>
 */
@SpringBootApplication(scanBasePackages = "com.bingge.admin")
public class BinggeAdminApplication {

    public static void main(String[] args) {
        SpringApplication.run(BinggeAdminApplication.class, args);
    }
}
