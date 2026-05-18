package com.bingge.admin.module.crawler.engine;

import com.bingge.admin.module.crawler.dto.CrawlerTaskDetailVO;
import com.fasterxml.jackson.databind.JsonNode;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 爬虫 HTTP 请求构建与请求头解析。
 * <p>AI-GENERATED (Cursor)</p>
 */
public final class CrawlerHttpHelper {

    private CrawlerHttpHelper() {
    }

    /**
     * 从任务配置与爬取规则中解析请求头（规则内 requestHeaders 优先，兼容旧版 authToken）。
     */
    public static Map<String, String> resolveHeaders(CrawlerTaskDetailVO task) {
        Map<String, String> headers = new LinkedHashMap<>();
        JsonNode rules = task.getCrawlRules();
        if (rules != null && rules.has("requestHeaders") && rules.get("requestHeaders").isArray()) {
            for (JsonNode node : rules.get("requestHeaders")) {
                String name = node.path("name").asText("").trim();
                String value = node.path("value").asText("");
                if (!name.isEmpty()) {
                    headers.put(name, value);
                }
            }
        }
        if (task.getAuthToken() != null && !task.getAuthToken().isBlank()) {
            headers.putIfAbsent("Authorization", "Bearer " + task.getAuthToken().trim());
        }
        return headers;
    }

    public static HttpClient defaultClient() {
        return HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(15))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    public static HttpResponse<String> fetch(String url, String userAgent, Map<String, String> headers)
            throws Exception {
        HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(30))
                .header("User-Agent", userAgent)
                .GET();
        headers.forEach(builder::header);
        return defaultClient().send(builder.build(), HttpResponse.BodyHandlers.ofString());
    }
}
