package com.bingge.admin.module.crawler.dto;

import com.fasterxml.jackson.databind.JsonNode;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * AI 解析创建页表单响应（不创建任务）。
 * <p>AI-GENERATED (Cursor)</p>
 */
public class AiParseResponse {

    private Map<String, Object> fields = new HashMap<>();
    private Map<String, Double> confidence = new HashMap<>();
    private List<String> missingFields = new ArrayList<>();
    private List<String> hints = new ArrayList<>();

    public Map<String, Object> getFields() {
        return fields;
    }

    public void setFields(Map<String, Object> fields) {
        this.fields = fields;
    }

    public Map<String, Double> getConfidence() {
        return confidence;
    }

    public void setConfidence(Map<String, Double> confidence) {
        this.confidence = confidence;
    }

    public List<String> getMissingFields() {
        return missingFields;
    }

    public void setMissingFields(List<String> missingFields) {
        this.missingFields = missingFields;
    }

    public List<String> getHints() {
        return hints;
    }

    public void setHints(List<String> hints) {
        this.hints = hints;
    }
}
