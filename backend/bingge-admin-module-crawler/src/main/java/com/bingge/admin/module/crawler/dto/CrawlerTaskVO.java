package com.bingge.admin.module.crawler.dto;

import java.time.Instant;

/**
 * 任务列表项（含最新 result 摘要）。
 * <p>AI-GENERATED (Cursor)</p>
 */
public class CrawlerTaskVO {

    private Long id;
    private String name;
    private String type;
    private String targetUrl;
    private String taskStatus;
    private String cronExpr;
    private Long latestResultId;
    private String latestResultStatus;
    private Integer latestProgressPct;
    private Instant latestResultStartedAt;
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

    public String getTaskStatus() {
        return taskStatus;
    }

    public void setTaskStatus(String taskStatus) {
        this.taskStatus = taskStatus;
    }

    public String getCronExpr() {
        return cronExpr;
    }

    public void setCronExpr(String cronExpr) {
        this.cronExpr = cronExpr;
    }

    public Long getLatestResultId() {
        return latestResultId;
    }

    public void setLatestResultId(Long latestResultId) {
        this.latestResultId = latestResultId;
    }

    public String getLatestResultStatus() {
        return latestResultStatus;
    }

    public void setLatestResultStatus(String latestResultStatus) {
        this.latestResultStatus = latestResultStatus;
    }

    public Integer getLatestProgressPct() {
        return latestProgressPct;
    }

    public void setLatestProgressPct(Integer latestProgressPct) {
        this.latestProgressPct = latestProgressPct;
    }

    public Instant getLatestResultStartedAt() {
        return latestResultStartedAt;
    }

    public void setLatestResultStartedAt(Instant latestResultStartedAt) {
        this.latestResultStartedAt = latestResultStartedAt;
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
