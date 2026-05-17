package com.bingge.admin.module.crawler.dto;

import com.fasterxml.jackson.databind.JsonNode;

import java.time.Instant;

/**
 * 任务配置明细。
 * <p>AI-GENERATED (Cursor)</p>
 */
public class CrawlerTaskDetailVO {

    private Long id;
    private String name;
    private String type;
    private String targetUrl;
    private String authToken;
    private JsonNode crawlRules;
    private String cronExpr;
    private Boolean riskCheckEnabled;
    private Boolean forceBypassRobots;
    private String taskStatus;
    private Instant createdAt;
    private Instant updatedAt;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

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

    public String getTaskStatus() {
        return taskStatus;
    }

    public void setTaskStatus(String taskStatus) {
        this.taskStatus = taskStatus;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}
