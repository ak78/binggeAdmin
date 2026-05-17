package com.bingge.admin.module.crawler.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 爬虫模块配置项。
 * <p>AI-GENERATED (Cursor)</p>
 */
@Component
@ConfigurationProperties(prefix = "bingge.admin.modules.crawler")
public class CrawlerProperties {

    private boolean enabled = true;
    private String resultStoragePath = "./data/crawler-results";
    private String userAgent = "binggeAdmin-Crawler/1.0";

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String getResultStoragePath() {
        return resultStoragePath;
    }

    public void setResultStoragePath(String resultStoragePath) {
        this.resultStoragePath = resultStoragePath;
    }

    public String getUserAgent() {
        return userAgent;
    }

    public void setUserAgent(String userAgent) {
        this.userAgent = userAgent;
    }
}
