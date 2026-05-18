package com.bingge.admin.module.crawler.service;

import com.bingge.admin.module.crawler.config.CrawlerProperties;
import com.bingge.admin.module.crawler.dto.CrawlerPreviewRequest;
import com.bingge.admin.module.crawler.dto.CrawlerPreviewResponse;
import com.bingge.admin.module.crawler.dto.CrawlerProbeSelectorRequest;
import com.bingge.admin.module.crawler.dto.CrawlerProbeSelectorResponse;
import com.bingge.admin.module.crawler.dto.CrawlerTaskDetailVO;
import com.bingge.admin.module.crawler.engine.CrawlerHttpHelper;
import com.bingge.admin.module.crawler.engine.CrawlerRuleProbe;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;

import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 爬取目标预览与选择器试选服务。
 * <p>HTML 页面预览由前端浏览器 iframe 直载，本服务仅用于 JSON 代理与选择器试选。</p>
 * <p>AI-GENERATED (Cursor)</p>
 */
@Service
public class CrawlerPreviewService {

    private static final int PREVIEW_MAX_CHARS = 80_000;
    private static final Pattern TITLE_PATTERN =
            Pattern.compile("<title[^>]*>([^<]*)</title>", Pattern.CASE_INSENSITIVE);

    private final CrawlerProperties properties;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public CrawlerPreviewService(CrawlerProperties properties) {
        this.properties = properties;
    }

    /**
     * 代理拉取目标响应，主要用于 JSON 接口预览（前端 CORS 失败时）。
     * 不解析、不改造 HTML，避免后端加载完整页面资源。
     */
    public CrawlerPreviewResponse preview(CrawlerPreviewRequest request) throws Exception {
        CrawlerTaskDetailVO task = toVo(request);
        String fetchUrl = request.getStepUrl() != null && !request.getStepUrl().isBlank()
                ? request.getStepUrl().trim()
                : request.getTargetUrl();
        Map<String, String> headers = CrawlerHttpHelper.resolveHeaders(task);
        HttpResponse<String> response = CrawlerHttpHelper.fetch(
                fetchUrl, properties.getUserAgent(), headers);

        CrawlerPreviewResponse result = new CrawlerPreviewResponse();
        result.setHttpStatus(response.statusCode());
        String body = response.body() == null ? "" : response.body();
        result.setContentLength(body.length());
        result.setContentType(CrawlerRuleProbe.detectContentType(body));

        if (response.statusCode() >= 400) {
            result.setBodyPreview("HTTP " + response.statusCode());
            return result;
        }

        if ("json".equals(result.getContentType())) {
            try {
                JsonNode node = objectMapper.readTree(body);
                result.setJsonPreview(node);
                String pretty = objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(node);
                applyBodyPreview(result, pretty);
            } catch (Exception ex) {
                applyBodyPreview(result, body);
            }
        } else {
            Matcher matcher = TITLE_PATTERN.matcher(body);
            if (matcher.find()) {
                result.setTitle(matcher.group(1).trim());
            }
            result.setBodyPreview(
                    "该地址返回 HTML。请在前端使用「网页」预览模式由浏览器直接加载，无需经后端。");
            result.setContentType("html");
        }
        return result;
    }

    public CrawlerProbeSelectorResponse probeSelector(CrawlerProbeSelectorRequest request) throws Exception {
        CrawlerTaskDetailVO task = toVo(request);
        Map<String, String> headers = CrawlerHttpHelper.resolveHeaders(task);
        HttpResponse<String> response = CrawlerHttpHelper.fetch(
                request.getTargetUrl(), properties.getUserAgent(), headers);
        CrawlerProbeSelectorResponse result = new CrawlerProbeSelectorResponse();
        if (response.statusCode() >= 400) {
            result.setMatchCount(0);
            return result;
        }
        String body = response.body() == null ? "" : response.body();
        List<String> samples = CrawlerRuleProbe.probeSelector(body, request.getSelector());
        result.setSamples(samples);
        result.setMatchCount(samples.size());
        return result;
    }

    private void applyBodyPreview(CrawlerPreviewResponse result, String body) {
        if (body.length() > PREVIEW_MAX_CHARS) {
            result.setBodyPreview(body.substring(0, PREVIEW_MAX_CHARS));
            result.setTruncated(true);
        } else {
            result.setBodyPreview(body);
            result.setTruncated(false);
        }
    }

    private CrawlerTaskDetailVO toVo(CrawlerPreviewRequest request) {
        CrawlerTaskDetailVO vo = new CrawlerTaskDetailVO();
        vo.setTargetUrl(request.getTargetUrl());
        vo.setAuthToken(request.getAuthToken());
        vo.setCrawlRules(request.getCrawlRules());
        return vo;
    }

    private CrawlerTaskDetailVO toVo(CrawlerProbeSelectorRequest request) {
        CrawlerTaskDetailVO vo = new CrawlerTaskDetailVO();
        vo.setTargetUrl(request.getTargetUrl());
        vo.setAuthToken(request.getAuthToken());
        vo.setCrawlRules(request.getCrawlRules());
        return vo;
    }
}
