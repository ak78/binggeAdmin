package com.bingge.admin.module.crawler.engine;

import com.bingge.admin.module.crawler.config.CrawlerProperties;
import com.bingge.admin.module.crawler.dto.CrawlerTaskDetailVO;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.stereotype.Component;

import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 爬虫抓取引擎（HTTP 直连 + 简单规则预览）。
 * <p>AI-GENERATED (Cursor)</p>
 */
@Component
public class CrawlerEngine {

    private final CrawlerProperties properties;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public CrawlerEngine(CrawlerProperties properties) {
        this.properties = properties;
    }

    /**
     * 执行抓取并落盘，返回结果文件路径与预览 JSON。
     */
    public CrawlOutcome crawl(CrawlerTaskDetailVO task, long resultId) throws Exception {
        Map<String, String> headers = CrawlerHttpHelper.resolveHeaders(task);
        HttpResponse<String> response = CrawlerHttpHelper.fetch(
                task.getTargetUrl(), properties.getUserAgent(), headers);
        if (response.statusCode() >= 400) {
            throw new IllegalStateException("HTTP " + response.statusCode());
        }
        String html = response.body();
        Path dir = Path.of(properties.getResultStoragePath());
        Files.createDirectories(dir);
        Path file = dir.resolve("result-" + resultId + ".html");
        Files.writeString(file, html == null ? "" : html, StandardCharsets.UTF_8);

        ObjectNode preview = objectMapper.createObjectNode();
        preview.put("httpStatus", response.statusCode());
        preview.put("contentLength", html == null ? 0 : html.length());
        extractTitle(html, preview);
        JsonNode rules = task.getCrawlRules();
        if (rules != null) {
            preview.set("extractedFields", CrawlerRuleProbe.extractFields(html, rules));
        }

        return new CrawlOutcome(file.toString(), preview);
    }

    private void extractTitle(String html, ObjectNode preview) {
        if (html == null) {
            return;
        }
        Matcher matcher = Pattern.compile("<title[^>]*>([^<]*)</title>", Pattern.CASE_INSENSITIVE).matcher(html);
        if (matcher.find()) {
            preview.put("title", matcher.group(1).trim());
        }
    }

    /**
     * 抓取结果。
     * <p>AI-GENERATED (Cursor)</p>
     */
    public record CrawlOutcome(String resultPath, JsonNode preview) {
    }
}
