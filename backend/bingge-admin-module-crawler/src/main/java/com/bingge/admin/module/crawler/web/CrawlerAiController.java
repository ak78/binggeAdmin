package com.bingge.admin.module.crawler.web;

import com.bingge.admin.module.crawler.dto.AiParseRequest;
import com.bingge.admin.module.crawler.dto.AiParseResponse;
import com.bingge.admin.module.crawler.service.AiFormParseService;
import com.bingge.admin.platform.common.R;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 爬虫 AI 辅助 API。
 * <p>AI-GENERATED (Cursor)</p>
 */
@Tag(name = "爬虫模块-AI")
@RestController
@RequestMapping("/api/modules/crawler/ai")
public class CrawlerAiController {

    private final AiFormParseService aiFormParseService;

    public CrawlerAiController(AiFormParseService aiFormParseService) {
        this.aiFormParseService = aiFormParseService;
    }

    @Operation(summary = "AI 解析需求并返回创建页表单字段")
    @PostMapping("/parse")
    public R<AiParseResponse> parse(@Valid @RequestBody AiParseRequest request) {
        return R.ok(aiFormParseService.parse(request));
    }
}
