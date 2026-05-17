package com.bingge.admin.module.crawler.web;

import com.bingge.admin.platform.common.R;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * 爬虫模块就绪检查（P0 占位，P1 起实现业务 API）。
 * <p>AI-GENERATED (Cursor)</p>
 */
@Tag(name = "爬虫模块")
@RestController
@RequestMapping("/api/modules/crawler")
public class CrawlerModuleHealthController {

    @Operation(summary = "爬虫模块健康检查")
    @GetMapping("/health")
    public R<Map<String, String>> health() {
        return R.ok(Map.of("module", "crawler", "status", "READY"));
    }
}
