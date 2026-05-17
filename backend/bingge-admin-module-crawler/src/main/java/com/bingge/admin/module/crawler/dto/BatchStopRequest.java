package com.bingge.admin.module.crawler.dto;

import jakarta.validation.constraints.NotEmpty;

import java.util.List;

/**
 * 批量停止任务请求体。
 * <p>AI-GENERATED (Cursor)</p>
 */
public class BatchStopRequest {

    @NotEmpty(message = "任务 ID 列表不能为空")
    private List<Long> taskIds;

    public List<Long> getTaskIds() {
        return taskIds;
    }

    public void setTaskIds(List<Long> taskIds) {
        this.taskIds = taskIds;
    }
}
