package com.bingge.admin.module.crawler.dto;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.NotBlank;

/**
 * 目标地址预览请求。
 * <p>AI-GENERATED (Cursor)</p>
 */
public class CrawlerPreviewRequest {

    @NotBlank(message = "目标地址不能为空")
    private String targetUrl;

    private String authToken;

    private JsonNode crawlRules;

    /** 多页流程时指定步骤 URL，为空则用 targetUrl */
    private String stepUrl;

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

    public String getStepUrl() {
        return stepUrl;
    }

    public void setStepUrl(String stepUrl) {
        this.stepUrl = stepUrl;
    }
}
