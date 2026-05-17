package com.bingge.admin.module.crawler.dto;

import com.bingge.admin.platform.common.PageQuery;

/**
 * 结果列表查询参数。
 * <p>AI-GENERATED (Cursor)</p>
 */
public class CrawlerResultQuery extends PageQuery {

    private Long taskId;
    private String status;

    public Long getTaskId() {
        return taskId;
    }

    public void setTaskId(Long taskId) {
        this.taskId = taskId;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
