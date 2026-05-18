package com.bingge.admin.module.crawler.dto;

import com.fasterxml.jackson.databind.JsonNode;

/**
 * 目标地址预览响应。
 * <p>AI-GENERATED (Cursor)</p>
 */
public class CrawlerPreviewResponse {

    private int httpStatus;
    private String contentType;
    private String title;
    private String bodyPreview;
    private boolean truncated;
    private JsonNode jsonPreview;
    private int contentLength;

    public int getHttpStatus() {
        return httpStatus;
    }

    public void setHttpStatus(int httpStatus) {
        this.httpStatus = httpStatus;
    }

    public String getContentType() {
        return contentType;
    }

    public void setContentType(String contentType) {
        this.contentType = contentType;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getBodyPreview() {
        return bodyPreview;
    }

    public void setBodyPreview(String bodyPreview) {
        this.bodyPreview = bodyPreview;
    }

    public boolean isTruncated() {
        return truncated;
    }

    public void setTruncated(boolean truncated) {
        this.truncated = truncated;
    }

    public JsonNode getJsonPreview() {
        return jsonPreview;
    }

    public void setJsonPreview(JsonNode jsonPreview) {
        this.jsonPreview = jsonPreview;
    }

    public int getContentLength() {
        return contentLength;
    }

    public void setContentLength(int contentLength) {
        this.contentLength = contentLength;
    }
}
