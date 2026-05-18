package com.bingge.admin.module.crawler.dto;

import java.util.ArrayList;
import java.util.List;

/**
 * 预爬虫验证响应。
 * <p>AI-GENERATED (Cursor)</p>
 */
public class CrawlerValidateResponse {

    private boolean passed;
    private List<String> warnings = new ArrayList<>();
    private List<String> errors = new ArrayList<>();
    private CrawlerValidateDetail detail;

    public boolean isPassed() {
        return passed;
    }

    public void setPassed(boolean passed) {
        this.passed = passed;
    }

    public List<String> getWarnings() {
        return warnings;
    }

    public void setWarnings(List<String> warnings) {
        this.warnings = warnings;
    }

    public List<String> getErrors() {
        return errors;
    }

    public void setErrors(List<String> errors) {
        this.errors = errors;
    }

    public CrawlerValidateDetail getDetail() {
        return detail;
    }

    public void setDetail(CrawlerValidateDetail detail) {
        this.detail = detail;
    }
}
