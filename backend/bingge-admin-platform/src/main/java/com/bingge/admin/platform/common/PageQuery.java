package com.bingge.admin.platform.common;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

/**
 * 分页查询参数。
 * <p>AI-GENERATED (Cursor)</p>
 */
public class PageQuery {

    @Min(1)
    private int page = 1;

    @Min(1)
    @Max(200)
    private int size = 20;

    public int getPage() {
        return page;
    }

    public void setPage(int page) {
        this.page = page;
    }

    public int getSize() {
        return size;
    }

    public void setSize(int size) {
        this.size = size;
    }

    /**
     * 用于 SQL OFFSET 的偏移量。
     */
    public int offset() {
        return (page - 1) * size;
    }
}
