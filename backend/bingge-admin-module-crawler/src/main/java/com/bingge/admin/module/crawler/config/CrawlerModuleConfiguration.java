package com.bingge.admin.module.crawler.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;

/**
 * 爬虫模块组件扫描配置。
 * <p>AI-GENERATED (Cursor)</p>
 */
@Configuration
@ComponentScan(basePackages = "com.bingge.admin.module.crawler")
@ConditionalOnProperty(prefix = "bingge.admin.modules.crawler", name = "enabled", havingValue = "true", matchIfMissing = true)
public class CrawlerModuleConfiguration {
}
