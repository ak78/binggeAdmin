package com.bingge.admin.module.crawler.dto;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.NotBlank;

/**
 * CSS 选择器试选请求。
 * <p>AI-GENERATED (Cursor)</p>
 */
public class CrawlerProbeSelectorRequest {

    @NotBlank(message = "目标地址不能为空")
    private String targetUrl;

    private String authToken;

    private JsonNode crawlRules;

    @NotBlank(message = "选择器不能为空")
    private String selector;

    public String getTargetUrl() {
        return targetUrl;
    }

    public void setTargetUrl(String targetUrl) {
        this.targetUrl = targetUrl;
    }

    public String getAuthToken() {
        return authToken;
    }

    public void setAuthToken(String authToken) {
        this.authToken = authToken;
    }

    public JsonNode getCrawlRules() {
        return crawlRules;
    }

    public void setCrawlRules(JsonNode crawlRules) {
        this.crawlRules = crawlRules;
    }

    public String getSelector() {
        return selector;
    }

    public void setSelector(String selector) {
        this.selector = selector;
    }
}
