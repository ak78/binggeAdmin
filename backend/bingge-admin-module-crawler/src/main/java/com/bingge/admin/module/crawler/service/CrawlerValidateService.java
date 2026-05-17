package com.bingge.admin.module.crawler.service;

import com.bingge.admin.module.crawler.config.CrawlerProperties;
import com.bingge.admin.module.crawler.dto.CrawlerTaskDetailVO;
import com.bingge.admin.module.crawler.dto.CrawlerTaskFormRequest;
import com.bingge.admin.module.crawler.dto.CrawlerValidateResponse;
import com.bingge.admin.module.crawler.engine.CrawlerEngine;
import com.bingge.admin.module.crawler.risk.ReachabilityResult;
import com.bingge.admin.module.crawler.risk.RiskControlService;
import com.bingge.admin.module.crawler.risk.RobotsCheckResult;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.stereotype.Service;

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
        CrawlerTaskDetailVO task = toDetailVo(request);

        if (request.getCrawlRules() == null || request.getCrawlRules().isNull()) {
            response.getErrors().add("爬取规则不能为空");
        }

        RobotsCheckResult robots = riskControlService.checkRobots(task);
        if (robots.getMessage() != null && !robots.isBlocked()) {
            response.getWarnings().add(robots.getMessage());
        }
        if (robots.isBlocked()) {
            response.getErrors().add(robots.getMessage());
        }

        ReachabilityResult reach = riskControlService.checkReachability(
                request.getTargetUrl(), request.getAuthToken(), properties.getUserAgent());
        if (reach.isReachable()) {
            response.getWarnings().add("目标可达: " + reach.getMessage());
        } else {
            response.getErrors().add("目标不可达: " + reach.getMessage());
        }

        probeRules(task, response);

        response.setPassed(response.getErrors().isEmpty());
        return response;
    }

    private void probeRules(CrawlerTaskDetailVO task, CrawlerValidateResponse response) {
        JsonNode rules = task.getCrawlRules();
        if (rules == null || !rules.has("selectors")) {
            response.getWarnings().add("未配置 selectors，将仅保存页面快照");
            return;
        }
        try {
            ReachabilityResult reach = riskControlService.checkReachability(
                    task.getTargetUrl(), task.getAuthToken(), properties.getUserAgent());
            if (!reach.isReachable()) {
                return;
            }
            var outcome = crawlerEngine.crawl(task, 0L);
            JsonNode preview = outcome.preview();
            if (preview.has("title")) {
                response.getWarnings().add("试跑成功，页面标题: " + preview.get("title").asText());
            } else {
                response.getWarnings().add("试跑成功，已获取页面内容");
            }
        } catch (Exception ex) {
            response.getWarnings().add("规则试跑未完成: " + ex.getMessage());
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
