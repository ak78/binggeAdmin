package com.bingge.admin.module.crawler.risk;

import com.bingge.admin.module.crawler.dto.CrawlerTaskDetailVO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Locale;
import java.util.Map;

/**
 * 爬虫风控前置检查（robots.txt）。
 * <p>AI-GENERATED (Cursor)</p>
 */
@Service
public class RiskControlService {

    private static final Logger log = LoggerFactory.getLogger(RiskControlService.class);

    private final HttpClient httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    /**
     * 执行前置风控；不通过时抛出 {@link RiskControlException}。
     */
    public void preCheck(CrawlerTaskDetailVO task) {
        RobotsCheckResult result = checkRobots(task);
        if (result.isBlocked()) {
            throw new RiskControlException(result.getMessage());
        }
    }

    /**
     * robots.txt 检查（验证接口使用，不抛异常）。
     */
    public RobotsCheckResult checkRobots(CrawlerTaskDetailVO task) {
        if (!Boolean.TRUE.equals(task.getRiskCheckEnabled())) {
            return new RobotsCheckResult(false, null);
        }
        if (Boolean.TRUE.equals(task.getForceBypassRobots())) {
            return new RobotsCheckResult(false, "已启用强制绕过 robots");
        }
        try {
            URI target = URI.create(task.getTargetUrl());
            String portPart = target.getPort() > 0 ? ":" + target.getPort() : "";
            URI robotsUri = URI.create(target.getScheme() + "://" + target.getHost() + portPart + "/robots.txt");
            HttpRequest request = HttpRequest.newBuilder(robotsUri)
                    .timeout(Duration.ofSeconds(10))
                    .GET()
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() >= 400) {
                return new RobotsCheckResult(false, "robots.txt 不可达，已跳过");
            }
            String body = response.body();
            if (body == null || body.isBlank()) {
                return new RobotsCheckResult(false, null);
            }
            String path = target.getPath() == null || target.getPath().isBlank() ? "/" : target.getPath();
            if (isDisallowed(body, path)) {
                return new RobotsCheckResult(true, "robots.txt 禁止爬取路径: " + path);
            }
            return new RobotsCheckResult(false, null);
        } catch (Exception ex) {
            log.warn("robots.txt check skipped: {}", ex.getMessage());
            return new RobotsCheckResult(false, "robots 检查异常，已跳过: " + ex.getMessage());
        }
    }

    /**
     * 目标 URL 可达性检查。
     */
    public ReachabilityResult checkReachability(String targetUrl, String authToken, String userAgent) {
        java.util.Map<String, String> headers = new java.util.LinkedHashMap<>();
        if (authToken != null && !authToken.isBlank()) {
            headers.put("Authorization", "Bearer " + authToken.trim());
        }
        return checkReachability(targetUrl, headers, userAgent);
    }

    /**
     * 目标 URL 可达性检查（支持多请求头）。
     */
    public ReachabilityResult checkReachability(String targetUrl, Map<String, String> headers, String userAgent) {
        try {
            HttpRequest.Builder builder = HttpRequest.newBuilder(URI.create(targetUrl))
                    .timeout(Duration.ofSeconds(15))
                    .header("User-Agent", userAgent)
                    .method("HEAD", HttpRequest.BodyPublishers.noBody());
            headers.forEach(builder::header);
            HttpResponse<Void> head = httpClient.send(builder.build(), HttpResponse.BodyHandlers.discarding());
            int code = head.statusCode();
            if (code == 405 || code == 501) {
                HttpRequest.Builder getBuilder = HttpRequest.newBuilder(URI.create(targetUrl))
                        .timeout(Duration.ofSeconds(15))
                        .header("User-Agent", userAgent)
                        .GET();
                headers.forEach(getBuilder::header);
                HttpRequest getReq = getBuilder.build();
                HttpResponse<String> getResp = httpClient.send(getReq, HttpResponse.BodyHandlers.ofString());
                code = getResp.statusCode();
            }
            if (code >= 400) {
                return new ReachabilityResult(false, "HTTP " + code);
            }
            return new ReachabilityResult(true, "HTTP " + code);
        } catch (Exception ex) {
            return new ReachabilityResult(false, ex.getMessage());
        }
    }

    private boolean isDisallowed(String robotsTxt, String path) {
        boolean inUserAgentAll = false;
        for (String line : robotsTxt.split("\n")) {
            String trimmed = line.trim();
            if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                continue;
            }
            String lower = trimmed.toLowerCase(Locale.ROOT);
            if (lower.startsWith("user-agent:")) {
                String agent = trimmed.substring("user-agent:".length()).trim();
                inUserAgentAll = "*".equals(agent) || agent.toLowerCase(Locale.ROOT).contains("bingge");
            } else if (inUserAgentAll && lower.startsWith("disallow:")) {
                String disallowPath = trimmed.substring("disallow:".length()).trim();
                if (!disallowPath.isEmpty() && path.startsWith(disallowPath)) {
                    return true;
                }
            }
        }
        return false;
    }
}
