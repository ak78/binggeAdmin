package com.bingge.admin.module.crawler.service;

import com.bingge.admin.module.crawler.dto.AiChatMessage;
import com.bingge.admin.module.crawler.dto.AiParseRequest;
import com.bingge.admin.module.crawler.dto.AiParseResponse;
import com.bingge.admin.platform.common.BizException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * AI 解析创建页表单（通义千问），仅填表不创建任务。
 * <p>AI-GENERATED (Cursor)</p>
 */
@Service
public class AiFormParseService {

    private static final Logger log = LoggerFactory.getLogger(AiFormParseService.class);

    private static final String SYSTEM_PROMPT = """
            你是 binggeAdmin 爬虫任务配置助手。根据用户描述输出 JSON，且仅输出 JSON，不要 markdown。
            字段：name, targetUrl, authToken, cronExpr, crawlRules, riskCheckEnabled, forceBypassRobots。
            crawlRules 为对象，可含 selectors 等。禁止输出 proxy 字段。
            Cron 为 6 位 Quartz 表达式，例如每天早上8点 -> 0 0 8 * * ?
            同时输出 confidence(字段->0~1), missingFields(数组), hints(数组)。
            示例：{"fields":{...},"confidence":{},"missingFields":[],"hints":["需用户点击保存才创建"]}
            """;

    private final ObjectProvider<ChatClient.Builder> chatClientBuilderProvider;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public AiFormParseService(ObjectProvider<ChatClient.Builder> chatClientBuilderProvider) {
        this.chatClientBuilderProvider = chatClientBuilderProvider;
    }

    public AiParseResponse parse(AiParseRequest request) {
        ChatClient.Builder builder = chatClientBuilderProvider.getIfAvailable();
        if (builder == null) {
            throw new BizException("AI 未配置，请设置环境变量 DASHSCOPE_API_KEY 并重启服务");
        }
        String userPrompt = buildUserPrompt(request);
        try {
            String raw = builder.build()
                    .prompt()
                    .system(SYSTEM_PROMPT)
                    .user(userPrompt)
                    .call()
                    .content();
            return mapResponse(raw);
        } catch (BizException ex) {
            throw ex;
        } catch (Exception ex) {
            log.error("AI parse failed", ex);
            throw new BizException("AI 解析失败: " + ex.getMessage());
        }
    }

    private String buildUserPrompt(AiParseRequest request) {
        StringBuilder sb = new StringBuilder();
        if (request.getCurrentDraft() != null && !request.getCurrentDraft().isEmpty()) {
            sb.append("当前表单草稿: ").append(request.getCurrentDraft()).append("\n");
        }
        sb.append("用户对话:\n");
        for (AiChatMessage msg : request.getMessages()) {
            sb.append(msg.getRole()).append(": ").append(msg.getContent()).append("\n");
        }
        return sb.toString();
    }

    private AiParseResponse mapResponse(String raw) throws Exception {
        String json = extractJson(raw);
        Map<String, Object> root = objectMapper.readValue(json, new TypeReference<>() {
        });
        AiParseResponse response = new AiParseResponse();
        Object fields = root.get("fields");
        if (fields instanceof Map<?, ?> map) {
            Map<String, Object> normalized = new LinkedHashMap<>();
            map.forEach((k, v) -> normalized.put(String.valueOf(k), v));
            response.setFields(normalized);
        }
        Object confidence = root.get("confidence");
        if (confidence instanceof Map<?, ?> map) {
            Map<String, Double> conf = new LinkedHashMap<>();
            map.forEach((k, v) -> conf.put(String.valueOf(k), toDouble(v)));
            response.setConfidence(conf);
        }
        response.setMissingFields(toStringList(root.get("missingFields")));
        List<String> hints = toStringList(root.get("hints"));
        if (hints.isEmpty()) {
            hints = new ArrayList<>();
            hints.add("AI 仅辅助填表，请确认后点击保存创建任务");
        }
        response.setHints(hints);
        return response;
    }

    private String extractJson(String raw) {
        if (!StringUtils.hasText(raw)) {
            throw new BizException("AI 返回为空");
        }
        String trimmed = raw.trim();
        int start = trimmed.indexOf('{');
        int end = trimmed.lastIndexOf('}');
        if (start >= 0 && end > start) {
            return trimmed.substring(start, end + 1);
        }
        return trimmed;
    }

    private double toDouble(Object v) {
        if (v instanceof Number n) {
            return n.doubleValue();
        }
        try {
            return Double.parseDouble(String.valueOf(v));
        } catch (Exception ex) {
            return 0.5d;
        }
    }

    @SuppressWarnings("unchecked")
    private List<String> toStringList(Object value) {
        if (value instanceof List<?> list) {
            List<String> result = new ArrayList<>();
            for (Object o : list) {
                result.add(String.valueOf(o));
            }
            return result;
        }
        return new ArrayList<>();
    }
}
