package com.bingge.admin.module.crawler.dto;

import com.fasterxml.jackson.databind.JsonNode;

/**
 * 预爬虫验证明细。
 * <p>AI-GENERATED (Cursor)</p>
 */
public class CrawlerValidateDetail {

    private RobotsSection robots;
    private ReachabilitySection reachability;
    private ProbeSection probe;

    public RobotsSection getRobots() {
        return robots;
    }

    public void setRobots(RobotsSection robots) {
        this.robots = robots;
    }

    public ReachabilitySection getReachability() {
        return reachability;
    }

    public void setReachability(ReachabilitySection reachability) {
        this.reachability = reachability;
    }

    public ProbeSection getProbe() {
        return probe;
    }

    public void setProbe(ProbeSection probe) {
        this.probe = probe;
    }

    /**
     * robots 检查明细。
     * <p>AI-GENERATED (Cursor)</p>
     */
    public static class RobotsSection {
        private boolean blocked;
        private String message;

        public boolean isBlocked() {
            return blocked;
        }

        public void setBlocked(boolean blocked) {
            this.blocked = blocked;
        }

        public String getMessage() {
            return message;
        }

        public void setMessage(String message) {
            this.message = message;
        }
    }

    /**
     * 可达性检查明细。
     * <p>AI-GENERATED (Cursor)</p>
     */
    public static class ReachabilitySection {
        private boolean reachable;
        private String message;

        public boolean isReachable() {
            return reachable;
        }

        public void setReachable(boolean reachable) {
            this.reachable = reachable;
        }

        public String getMessage() {
            return message;
        }

        public void setMessage(String message) {
            this.message = message;
        }
    }

    /**
     * 规则试跑明细。
     * <p>AI-GENERATED (Cursor)</p>
     */
    public static class ProbeSection {
        private boolean success;
        private String message;
        private int httpStatus;
        private String contentType;
        private String title;
        private JsonNode extractedFields;
        private String bodySnippet;
        private Integer pipelineStepCount;

        public boolean isSuccess() {
            return success;
        }

        public void setSuccess(boolean success) {
            this.success = success;
        }

        public String getMessage() {
            return message;
        }

        public void setMessage(String message) {
            this.message = message;
        }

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

        public JsonNode getExtractedFields() {
            return extractedFields;
        }

        public void setExtractedFields(JsonNode extractedFields) {
            this.extractedFields = extractedFields;
        }

        public String getBodySnippet() {
            return bodySnippet;
        }

        public void setBodySnippet(String bodySnippet) {
            this.bodySnippet = bodySnippet;
        }

        public Integer getPipelineStepCount() {
            return pipelineStepCount;
        }

        public void setPipelineStepCount(Integer pipelineStepCount) {
            this.pipelineStepCount = pipelineStepCount;
        }
    }
}
