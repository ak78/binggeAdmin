package com.bingge.admin.module.crawler.engine;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 爬取规则试跑：CSS 选择器探测与字段提取预览。
 * <p>AI-GENERATED (Cursor)</p>
 */
public final class CrawlerRuleProbe {

    private static final int MAX_SAMPLES = 8;
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private CrawlerRuleProbe() {
    }

    public static boolean looksLikeJson(String body) {
        if (body == null) {
            return false;
        }
        String trimmed = body.stripLeading();
        return trimmed.startsWith("{") || trimmed.startsWith("[");
    }

    public static String detectContentType(String body) {
        return looksLikeJson(body) ? "json" : "html";
    }

    public static List<String> probeSelector(String html, String selector) {
        List<String> samples = new ArrayList<>();
        if (html == null || selector == null || selector.isBlank()) {
            return samples;
        }
        try {
            Document doc = Jsoup.parse(html);
            Elements elements = doc.select(selector.trim());
            for (Element el : elements) {
                if (samples.size() >= MAX_SAMPLES) {
                    break;
                }
                String text = el.text().strip();
                if (text.isEmpty() && el.hasAttr("href")) {
                    text = el.attr("href");
                }
                if (!text.isEmpty()) {
                    samples.add(text.length() > 200 ? text.substring(0, 200) + "…" : text);
                }
            }
        } catch (Exception ignored) {
            // 非法选择器
        }
        return samples;
    }

    public static ObjectNode extractFields(String html, JsonNode rules) {
        ObjectNode extracted = MAPPER.createObjectNode();
        if (html == null || rules == null) {
            return extracted;
        }
        Map<String, String> selectors = collectSelectors(rules);
        for (Map.Entry<String, String> entry : selectors.entrySet()) {
            List<String> samples = probeSelector(html, entry.getValue());
            ArrayNode arr = extracted.putArray(entry.getKey());
            for (String s : samples) {
                arr.add(s);
            }
        }
        return extracted;
    }

    private static Map<String, String> collectSelectors(JsonNode rules) {
        Map<String, String> map = new LinkedHashMap<>();
        if (rules.has("selectors") && rules.get("selectors").isObject()) {
            rules.get("selectors").fields().forEachRemaining(e -> map.put(e.getKey(), e.getValue().asText()));
        }
        if (rules.has("steps") && rules.get("steps").isArray() && !rules.get("steps").isEmpty()) {
            JsonNode first = rules.get("steps").get(0);
            if (first.has("selectors") && first.get("selectors").isObject()) {
                first.get("selectors").fields().forEachRemaining(e -> map.put(e.getKey(), e.getValue().asText()));
            }
        }
        return map;
    }
}
