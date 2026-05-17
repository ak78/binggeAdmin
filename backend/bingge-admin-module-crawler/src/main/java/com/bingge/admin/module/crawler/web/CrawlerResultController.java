package com.bingge.admin.module.crawler.web;

import com.bingge.admin.module.crawler.dto.CrawlerResultQuery;
import com.bingge.admin.module.crawler.dto.CrawlerResultVO;
import com.bingge.admin.module.crawler.service.CrawlerResultService;
import com.bingge.admin.module.crawler.service.ResultExportService;
import com.bingge.admin.platform.common.PageQuery;
import com.bingge.admin.platform.common.PageResult;
import com.bingge.admin.platform.common.R;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 爬虫执行结果 API。
 * <p>AI-GENERATED (Cursor)</p>
 */
@Tag(name = "爬虫模块-结果")
@RestController
@RequestMapping("/api/modules/crawler")
public class CrawlerResultController {

    private final CrawlerResultService resultService;
    private final ResultExportService exportService;

    public CrawlerResultController(CrawlerResultService resultService, ResultExportService exportService) {
        this.resultService = resultService;
        this.exportService = exportService;
    }

    @Operation(summary = "分页查询全部执行结果")
    @GetMapping("/results")
    public R<PageResult<CrawlerResultVO>> page(CrawlerResultQuery query) {
        return R.ok(resultService.page(query));
    }

    @Operation(summary = "查询单次结果详情")
    @GetMapping("/results/{id}")
    public R<CrawlerResultVO> get(@PathVariable long id) {
        return R.ok(resultService.getById(id));
    }

    @Operation(summary = "查询指定任务下的历史结果列表")
    @GetMapping("/tasks/{taskId}/results")
    public R<PageResult<CrawlerResultVO>> listByTask(@PathVariable long taskId, PageQuery query) {
        return R.ok(resultService.pageByTaskId(taskId, query));
    }

    @Operation(summary = "导出单次结果")
    @GetMapping("/results/{id}/export")
    public ResponseEntity<byte[]> export(@PathVariable long id,
                                         @RequestParam(defaultValue = "csv") String format) {
        ResultExportService.ExportFile file = exportService.export(id, format);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + file.filename() + "\"")
                .contentType(MediaType.parseMediaType(file.contentType()))
                .body(file.content());
    }
}
