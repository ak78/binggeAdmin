package com.bingge.admin.module.crawler.dto;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * 创建/更新爬虫任务请求体。
 * <p>AI-GENERATED (Cursor)</p>
 */
public class CrawlerTaskFormRequest {

    @NotBlank(message = "任务名称不能为空")
    private String name;

    private String type;

    @NotBlank(message = "目标地址不能为空")
    private String targetUrl;

    private String authToken;

    @NotNull(message = "爬取规则不能为空")
    private JsonNode crawlRules;

    private String cronExpr;

    private Boolean riskCheckEnabled = true;

    private Boolean forceBypassRobots = false;

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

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

    public String getCronExpr() {
        return cronExpr;
    }

    public void setCronExpr(String cronExpr) {
        this.cronExpr = cronExpr;
    }

    public Boolean getRiskCheckEnabled() {
        return riskCheckEnabled;
    }

    public void setRiskCheckEnabled(Boolean riskCheckEnabled) {
        this.riskCheckEnabled = riskCheckEnabled;
    }

    public Boolean getForceBypassRobots() {
        return forceBypassRobots;
    }

    public void setForceBypassRobots(Boolean forceBypassRobots) {
        this.forceBypassRobots = forceBypassRobots;
    }
}
