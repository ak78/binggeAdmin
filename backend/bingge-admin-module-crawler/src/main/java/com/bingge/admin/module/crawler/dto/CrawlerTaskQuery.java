package com.bingge.admin.module.crawler.dto;

import com.bingge.admin.platform.common.PageQuery;

/**
 * 任务列表查询参数。
 * <p>AI-GENERATED (Cursor)</p>
 */
public class CrawlerTaskQuery extends PageQuery {

    private String type;
    private String name;
    private String targetUrl;
    private String taskStatus;
    private String latestResultStatus;

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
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

    public String getLatestResultStatus() {
        return latestResultStatus;
    }

    public void setLatestResultStatus(String latestResultStatus) {
        this.latestResultStatus = latestResultStatus;
    }
}
