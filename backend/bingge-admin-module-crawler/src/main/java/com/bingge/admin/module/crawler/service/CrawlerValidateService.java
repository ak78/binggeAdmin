package com.bingge.admin.module.crawler.service;

import com.bingge.admin.module.crawler.config.CrawlerProperties;
import com.bingge.admin.module.crawler.dto.CrawlerTaskDetailVO;
import com.bingge.admin.module.crawler.dto.CrawlerTaskFormRequest;
import com.bingge.admin.module.crawler.dto.CrawlerValidateDetail;
import com.bingge.admin.module.crawler.dto.CrawlerValidateResponse;
import com.bingge.admin.module.crawler.engine.CrawlerEngine;
import com.bingge.admin.module.crawler.engine.CrawlerHttpHelper;
import com.bingge.admin.module.crawler.engine.CrawlerRuleProbe;
import com.bingge.admin.module.crawler.risk.ReachabilityResult;
import com.bingge.admin.module.crawler.risk.RiskControlService;
import com.bingge.admin.module.crawler.risk.RobotsCheckResult;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.stereotype.Service;

import java.net.http.HttpResponse;
import java.util.Map;

/**
 * 预爬虫验证服务。
 * <p>AI-GENERATED (Cursor)</p>
 */
@Service
public class CrawlerValidateService {

    private final RiskControlService riskControlService;
    private final CrawlerProperties properties;
    private final CrawlerEngine crawlerEngine;

    public CrawlerValidateService(RiskControlService riskControlService,
                                  CrawlerProperties properties,
                                  CrawlerEngine crawlerEngine) {
        this.riskControlService = riskControlService;
        this.properties = properties;
        this.crawlerEngine = crawlerEngine;
    }

    public CrawlerValidateResponse validate(CrawlerTaskFormRequest request) {
        CrawlerValidateResponse response = new CrawlerValidateResponse();
        CrawlerValidateDetail detail = new CrawlerValidateDetail();
        response.setDetail(detail);

        CrawlerTaskDetailVO task = toDetailVo(request);

        if (request.getCrawlRules() == null || request.getCrawlRules().isNull()) {
            response.getErrors().add("爬取规则不能为空");
        }

        RobotsCheckResult robots = riskControlService.checkRobots(task);
        CrawlerValidateDetail.RobotsSection robotsSection = new CrawlerValidateDetail.RobotsSection();
        robotsSection.setBlocked(robots.isBlocked());
        robotsSection.setMessage(robots.getMessage() != null ? robots.getMessage() : "未触发 robots 限制");
        detail.setRobots(robotsSection);
        if (robots.getMessage() != null && !robots.isBlocked()) {
            response.getWarnings().add(robots.getMessage());
        }
        if (robots.isBlocked()) {
            response.getErrors().add(robots.getMessage());
        }

        Map<String, String> headers = CrawlerHttpHelper.resolveHeaders(task);
        ReachabilityResult reach = riskControlService.checkReachability(
                request.getTargetUrl(), headers, properties.getUserAgent());
        CrawlerValidateDetail.ReachabilitySection reachSection = new CrawlerValidateDetail.ReachabilitySection();
        reachSection.setReachable(reach.isReachable());
        reachSection.setMessage(reach.getMessage());
        detail.setReachability(reachSection);
        if (reach.isReachable()) {
            response.getWarnings().add("目标可达: " + reach.getMessage());
        } else {
            response.getErrors().add("目标不可达: " + reach.getMessage());
        }

        probeRules(task, response, detail);

        response.setPassed(response.getErrors().isEmpty());
        return response;
    }

    private void probeRules(CrawlerTaskDetailVO task, CrawlerValidateResponse response,
                            CrawlerValidateDetail detail) {
        JsonNode rules = task.getCrawlRules();
        CrawlerValidateDetail.ProbeSection probe = new CrawlerValidateDetail.ProbeSection();
        detail.setProbe(probe);

        if (rules == null) {
            probe.setSuccess(false);
            probe.setMessage("未配置爬取规则");
            return;
        }

        if (rules.has("steps") && rules.get("steps").isArray()) {
            probe.setPipelineStepCount(rules.get("steps").size());
            response.getWarnings().add("已配置多页流转 " + rules.get("steps").size() + " 步，试跑将验证入口页");
        }

        boolean hasSelectors = (rules.has("selectors") && rules.get("selectors").size() > 0)
                || (rules.has("steps") && rules.get("steps").isArray() && !rules.get("steps").isEmpty()
                && rules.get("steps").get(0).has("selectors"));
        if (!hasSelectors) {
            probe.setSuccess(false);
            probe.setMessage("未配置字段选择器，将仅保存页面快照");
            response.getWarnings().add(probe.getMessage());
            return;
        }

        try {
            Map<String, String> headers = CrawlerHttpHelper.resolveHeaders(task);
            HttpResponse<String> httpResp = CrawlerHttpHelper.fetch(
                    task.getTargetUrl(), properties.getUserAgent(), headers);
            probe.setHttpStatus(httpResp.statusCode());
            if (httpResp.statusCode() >= 400) {
                probe.setSuccess(false);
                probe.setMessage("试跑失败: HTTP " + httpResp.statusCode());
                response.getWarnings().add(probe.getMessage());
                return;
            }
            String body = httpResp.body() == null ? "" : httpResp.body();
            probe.setContentType(CrawlerRuleProbe.detectContentType(body));
            var extracted = CrawlerRuleProbe.extractFields(body, rules);
            probe.setExtractedFields(extracted);
            if (body.length() > 2000) {
                probe.setBodySnippet(body.substring(0, 2000) + "…");
            } else {
                probe.setBodySnippet(body);
            }

            var outcome = crawlerEngine.crawl(task, 0L);
            JsonNode preview = outcome.preview();
            if (preview.has("title")) {
                probe.setTitle(preview.get("title").asText());
            }
            probe.setSuccess(true);
            probe.setMessage("规则试跑成功，已提取 " + extracted.size() + " 个字段");
            response.getWarnings().add("试跑成功" + (probe.getTitle() != null ? "，页面标题: " + probe.getTitle() : ""));
        } catch (Exception ex) {
            probe.setSuccess(false);
            probe.setMessage("规则试跑未完成: " + ex.getMessage());
            response.getWarnings().add(probe.getMessage());
        }
    }

    private CrawlerTaskDetailVO toDetailVo(CrawlerTaskFormRequest request) {
        CrawlerTaskDetailVO vo = new CrawlerTaskDetailVO();
        vo.setTargetUrl(request.getTargetUrl());
        vo.setAuthToken(request.getAuthToken());
        vo.setCrawlRules(request.getCrawlRules());
        vo.setRiskCheckEnabled(request.getRiskCheckEnabled());
        vo.setForceBypassRobots(request.getForceBypassRobots());
        return vo;
    }
}
