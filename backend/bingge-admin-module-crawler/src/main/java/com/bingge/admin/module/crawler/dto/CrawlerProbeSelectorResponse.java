package com.bingge.admin.module.crawler.dto;

import java.util.ArrayList;
import java.util.List;

/**
 * CSS 选择器试选响应。
 * <p>AI-GENERATED (Cursor)</p>
 */
public class CrawlerProbeSelectorResponse {

    private int matchCount;
    private List<String> samples = new ArrayList<>();

    public int getMatchCount() {
        return matchCount;
    }

    public void setMatchCount(int matchCount) {
        this.matchCount = matchCount;
    }

    public List<String> getSamples() {
        return samples;
    }

    public void setSamples(List<String> samples) {
        this.samples = samples;
    }
}
