package com.bingge.admin.module.crawler.web;

import com.bingge.admin.module.crawler.dto.BatchStopRequest;
import com.bingge.admin.module.crawler.dto.CrawlerTaskDetailVO;
import com.bingge.admin.module.crawler.dto.CrawlerTaskFormRequest;
import com.bingge.admin.module.crawler.dto.CrawlerTaskQuery;
import com.bingge.admin.module.crawler.dto.CrawlerTaskVO;
import com.bingge.admin.module.crawler.dto.StartTaskResponse;
import com.bingge.admin.module.crawler.dto.CrawlerPreviewRequest;
import com.bingge.admin.module.crawler.dto.CrawlerPreviewResponse;
import com.bingge.admin.module.crawler.dto.CrawlerProbeSelectorRequest;
import com.bingge.admin.module.crawler.dto.CrawlerProbeSelectorResponse;
import com.bingge.admin.module.crawler.dto.CrawlerValidateResponse;
import com.bingge.admin.module.crawler.dto.CrawlerEmbedSessionResponse;
import com.bingge.admin.module.crawler.service.CrawlerEmbedSessionService;
import com.bingge.admin.module.crawler.service.CrawlerPreviewService;
import com.bingge.admin.module.crawler.service.CrawlerTaskService;
import com.bingge.admin.module.crawler.service.CrawlerValidateService;
import com.bingge.admin.platform.common.PageResult;
import com.bingge.admin.platform.common.R;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 爬虫任务 API。
 * <p>AI-GENERATED (Cursor)</p>
 */
@Tag(name = "爬虫模块-任务")
@RestController
@RequestMapping("/api/modules/crawler/tasks")
public class CrawlerTaskController {

    private final CrawlerTaskService taskService;
    private final CrawlerValidateService validateService;
    private final CrawlerPreviewService previewService;
    private final CrawlerEmbedSessionService embedSessionService;

    public CrawlerTaskController(CrawlerTaskService taskService,
                               CrawlerValidateService validateService,
                               CrawlerPreviewService previewService,
                               CrawlerEmbedSessionService embedSessionService) {
        this.taskService = taskService;
        this.validateService = validateService;
        this.previewService = previewService;
        this.embedSessionService = embedSessionService;
    }

    @Operation(summary = "分页查询爬虫任务列表")
    @GetMapping
    public R<PageResult<CrawlerTaskVO>> page(CrawlerTaskQuery query) {
        return R.ok(taskService.page(query));
    }

    @Operation(summary = "查询已有任务类型")
    @GetMapping("/types")
    public R<List<String>> types() {
        return R.ok(taskService.listDistinctTypes());
    }

    @Operation(summary = "创建爬虫任务")
    @PostMapping
    public R<Map<String, Long>> create(@Valid @RequestBody CrawlerTaskFormRequest request) {
        long id = taskService.create(request);
        return R.ok(Map.of("id", id));
    }

    @Operation(summary = "查询任务配置明细")
    @GetMapping("/{id}")
    public R<CrawlerTaskDetailVO> get(@PathVariable long id) {
        return R.ok(taskService.getById(id));
    }

    @Operation(summary = "更新任务配置")
    @PutMapping("/{id}")
    public R<Void> update(@PathVariable long id, @Valid @RequestBody CrawlerTaskFormRequest request) {
        taskService.update(id, request);
        return R.ok();
    }

    @Operation(summary = "逻辑删除任务")
    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable long id) {
        taskService.delete(id);
        return R.ok();
    }

    @Operation(summary = "停止单个任务")
    @PostMapping("/{id}/stop")
    public R<Void> stop(@PathVariable long id) {
        taskService.stop(id);
        return R.ok();
    }

    @Operation(summary = "批量停止任务")
    @PostMapping("/batch-stop")
    public R<Void> batchStop(@Valid @RequestBody BatchStopRequest request) {
        taskService.batchStop(request);
        return R.ok();
    }

    @Operation(summary = "手动触发单次爬取")
    @PostMapping("/{id}/start")
    public R<StartTaskResponse> start(@PathVariable long id) {
        return R.ok(taskService.start(id));
    }

    @Operation(summary = "预爬虫验证")
    @PostMapping("/validate")
    public R<CrawlerValidateResponse> validate(@Valid @RequestBody CrawlerTaskFormRequest request) {
        return R.ok(validateService.validate(request));
    }

    @Operation(summary = "代理预览 JSON 接口（HTML 由前端浏览器直载）")
    @PostMapping("/preview")
    public R<CrawlerPreviewResponse> preview(@Valid @RequestBody CrawlerPreviewRequest request) throws Exception {
        return R.ok(previewService.preview(request));
    }

    @Operation(summary = "创建网页嵌入预览会话（同源 iframe，可带请求头）")
    @PostMapping("/embed-session")
    public R<CrawlerEmbedSessionResponse> createEmbedSession(@Valid @RequestBody CrawlerPreviewRequest request)
            throws Exception {
        CrawlerEmbedSessionResponse response = new CrawlerEmbedSessionResponse();
        response.setEmbedId(embedSessionService.createSession(request));
        return R.ok(response);
    }

    @Operation(summary = "获取嵌入预览 HTML（供 iframe src 使用，静态只读）")
    @GetMapping(value = "/embed-session/{embedId}", produces = MediaType.TEXT_HTML_VALUE)
    public ResponseEntity<String> embedSession(@PathVariable String embedId) {
        String html = embedSessionService.renderHtml(embedId);
        return ResponseEntity.ok()
                .contentType(MediaType.TEXT_HTML)
                .header("X-Frame-Options", "SAMEORIGIN")
                .body(html);
    }

    @Operation(summary = "试选 CSS 选择器")
    @PostMapping("/probe-selector")
    public R<CrawlerProbeSelectorResponse> probeSelector(
            @Valid @RequestBody CrawlerProbeSelectorRequest request) throws Exception {
        return R.ok(previewService.probeSelector(request));
    }
}
