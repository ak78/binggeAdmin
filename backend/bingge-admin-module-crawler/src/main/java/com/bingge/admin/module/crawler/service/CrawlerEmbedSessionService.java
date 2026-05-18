package com.bingge.admin.module.crawler.service;

import com.bingge.admin.module.crawler.config.CrawlerProperties;
import com.bingge.admin.module.crawler.dto.CrawlerPreviewRequest;
import com.bingge.admin.module.crawler.dto.CrawlerTaskDetailVO;
import com.bingge.admin.module.crawler.engine.CrawlerHttpHelper;
import com.bingge.admin.module.crawler.engine.CrawlerRuleProbe;
import com.bingge.admin.module.crawler.engine.EmbedPreviewSanitizer;
import com.bingge.admin.platform.common.BizException;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpResponse;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 网页嵌入预览：后端拉取 HTML 后静态化展示（剥离脚本，防止 iframe 内 JS 拖死管理端）。
 * <p>AI-GENERATED (Cursor)</p>
 */
@Service
public class CrawlerEmbedSessionService {

    private static final int SESSION_TTL_SECONDS = 600;

    private final CrawlerProperties properties;
    private final ConcurrentHashMap<String, EmbedSession> sessions = new ConcurrentHashMap<>();

    public CrawlerEmbedSessionService(CrawlerProperties properties) {
        this.properties = properties;
    }

    /**
     * 创建会话并预渲染 HTML（仅拉取一次目标页）。
     */
    public String createSession(CrawlerPreviewRequest request) throws Exception {
        String fetchUrl = resolveFetchUrl(request);
        validateUrl(fetchUrl);
        String html = fetchAndSanitize(request, fetchUrl);
        String id = UUID.randomUUID().toString().replace("-", "");
        sessions.put(id, new EmbedSession(fetchUrl, Instant.now().plusSeconds(SESSION_TTL_SECONDS), html));
        return id;
    }

    public String renderHtml(String embedId) {
        EmbedSession session = sessions.get(embedId);
        if (session == null || session.expiresAt().isBefore(Instant.now())) {
            sessions.remove(embedId);
            throw new BizException("预览会话已过期，请重新加载预览");
        }
        return session.html();
    }

    private String fetchAndSanitize(CrawlerPreviewRequest request, String fetchUrl) throws Exception {
        CrawlerTaskDetailVO task = toVo(request);
        Map<String, String> headers = CrawlerHttpHelper.resolveHeaders(task);
        HttpResponse<String> response = CrawlerHttpHelper.fetch(
                fetchUrl, properties.getUserAgent(), headers);

        if (response.statusCode() >= 400) {
            return errorHtml(fetchUrl, "HTTP " + response.statusCode());
        }

        String body = response.body() == null ? "" : response.body();
        if (CrawlerRuleProbe.looksLikeJson(body)) {
            return errorHtml(fetchUrl, "该地址返回 JSON，请使用「JSON 接口」预览模式");
        }

        return EmbedPreviewSanitizer.toStaticPreviewDocument(body, fetchUrl);
    }

    private String errorHtml(String url, String message) {
        return """
                <!DOCTYPE html><html><head><meta charset="UTF-8"></head>
                <body style="font-family:sans-serif;padding:24px;">
                <h3>预览失败</h3><p>%s</p><p style="color:#909399;font-size:13px;">%s</p>
                </body></html>
                """.formatted(message, url);
    }

    private void validateUrl(String url) {
        try {
            URI uri = URI.create(url);
            String scheme = uri.getScheme();
            if (scheme == null || (!scheme.equalsIgnoreCase("http") && !scheme.equalsIgnoreCase("https"))) {
                throw new BizException("仅支持 http/https 地址");
            }
        } catch (IllegalArgumentException ex) {
            throw new BizException("地址格式无效");
        }
    }

    private String resolveFetchUrl(CrawlerPreviewRequest request) {
        if (request.getStepUrl() != null && !request.getStepUrl().isBlank()) {
            return request.getStepUrl().trim();
        }
        return request.getTargetUrl().trim();
    }

    private CrawlerTaskDetailVO toVo(CrawlerPreviewRequest request) {
        CrawlerTaskDetailVO vo = new CrawlerTaskDetailVO();
        vo.setTargetUrl(request.getTargetUrl());
        vo.setAuthToken(request.getAuthToken());
        vo.setCrawlRules(request.getCrawlRules());
        return vo;
    }

    private record EmbedSession(String fetchUrl, Instant expiresAt, String html) {
    }
}
