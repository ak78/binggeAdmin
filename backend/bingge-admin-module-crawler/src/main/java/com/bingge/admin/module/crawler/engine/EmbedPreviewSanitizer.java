package com.bingge.admin.module.crawler.engine;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;

import java.net.URI;

/**
 * 嵌入预览 HTML  sanitize：静态只读，避免目标站 JS 在 iframe 内拖死管理端页面。
 * <p>AI-GENERATED (Cursor)</p>
 */
public final class EmbedPreviewSanitizer {

    private static final int MAX_HTML_CHARS = 512 * 1024;

    private static final String PREVIEW_STYLE = """
            html, body { margin: 0; padding: 0; background: #fff; }
            #bingge-embed-banner { position: sticky; top: 0; z-index: 99999; padding: 8px 12px;
              background: #ecf5ff; color: #409eff; font-size: 12px; border-bottom: 1px solid #d9ecff; }
            a[data-preview-href] { color: #409eff; text-decoration: underline; pointer-events: none; }
            """;

    private EmbedPreviewSanitizer() {
    }

    public static String toStaticPreviewDocument(String rawHtml, String pageUrl) {
        if (rawHtml == null || rawHtml.isBlank()) {
            return minimalDoc(pageUrl, "（空内容）");
        }
        String input = rawHtml.length() > MAX_HTML_CHARS
                ? rawHtml.substring(0, MAX_HTML_CHARS) + "\n<!-- truncated -->"
                : rawHtml;

        String baseUri = URI.create(pageUrl.trim()).resolve(".").toString();
        Document doc = Jsoup.parse(input, baseUri);

        doc.select("script, noscript, iframe, frame, frameset, object, embed, applet").remove();
        doc.select("meta[http-equiv=X-Frame-Options], meta[http-equiv=Content-Security-Policy], meta[http-equiv=refresh]").remove();
        doc.select("link[rel=preload][as=script], link[rel=modulepreload], link[rel=prefetch]").remove();
        doc.select("base").remove();

        absolutizeAttr(doc, "link[rel=stylesheet]", "href");
        absolutizeAttr(doc, "img[src]", "src");
        absolutizeAttr(doc, "source[src]", "src");
        absolutizeAttr(doc, "video[src]", "src");
        absolutizeAttr(doc, "audio[src]", "src");

        for (Element anchor : doc.select("a[href]")) {
            String abs = anchor.absUrl("href");
            if (abs.isBlank()) {
                abs = anchor.attr("href");
            }
            anchor.attr("data-preview-href", abs);
            anchor.removeAttr("href");
            anchor.removeAttr("target");
            anchor.removeAttr("onclick");
        }

        Element head = doc.head();
        if (head == null) {
            head = doc.prependElement("head");
        }
        head.prependElement("base").attr("href", baseUri);
        head.appendElement("meta").attr("charset", "UTF-8");
        head.appendElement("style").text(PREVIEW_STYLE);

        Element body = doc.body();
        if (body == null) {
            body = doc.appendElement("body");
        }
        body.prepend(
                "<div id=\"bingge-embed-banner\">静态只读预览（已禁用脚本，仅用于对照页面结构配置选择器）</div>");
        return doc.outerHtml();
    }

    private static void absolutizeAttr(Document doc, String selector, String attr) {
        for (Element el : doc.select(selector)) {
            String raw = el.attr(attr);
            if (raw.isBlank() || raw.startsWith("#") || raw.startsWith("data:") || raw.startsWith("javascript:")) {
                continue;
            }
            String abs = el.absUrl(attr);
            if (!abs.isBlank()) {
                el.attr(attr, abs);
            }
        }
    }

    private static String minimalDoc(String pageUrl, String message) {
        return toStaticPreviewDocument(
                "<html><head></head><body><p>" + message + "</p></body></html>", pageUrl);
    }
}
