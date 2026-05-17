package com.bingge.admin.module.crawler.service;

import com.bingge.admin.module.crawler.dto.CrawlerResultVO;
import com.bingge.admin.module.crawler.repository.CrawlerJobResultRepository;
import com.bingge.admin.module.crawler.repository.CrawlerResultItemRepository;
import com.bingge.admin.platform.common.BizException;
import com.fasterxml.jackson.databind.JsonNode;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 爬虫结果导出服务（CSV / Excel）。
 * <p>AI-GENERATED (Cursor)</p>
 */
@Service
public class ResultExportService {

    private final CrawlerJobResultRepository resultRepository;
    private final CrawlerResultItemRepository itemRepository;

    public ResultExportService(CrawlerJobResultRepository resultRepository,
                               CrawlerResultItemRepository itemRepository) {
        this.resultRepository = resultRepository;
        this.itemRepository = itemRepository;
    }

    public ExportFile export(long resultId, String format) {
        CrawlerResultVO result = resultRepository.findById(resultId)
                .orElseThrow(() -> new BizException("结果记录不存在"));
        List<Map<String, Object>> rows = itemRepository.findRowsByResultId(resultId);
        if (rows.isEmpty()) {
            rows = buildRowsFromPreview(result);
        }
        String normalized = format == null ? "csv" : format.toLowerCase();
        return switch (normalized) {
            case "xlsx", "excel" -> exportExcel(result, rows);
            case "csv" -> exportCsv(result, rows);
            default -> throw new BizException("不支持的导出格式: " + format);
        };
    }

    private List<Map<String, Object>> buildRowsFromPreview(CrawlerResultVO result) {
        List<Map<String, Object>> rows = new ArrayList<>();
        Map<String, Object> meta = new java.util.LinkedHashMap<>();
        meta.put("resultId", result.getId());
        meta.put("taskId", result.getTaskId());
        meta.put("taskName", result.getTaskName());
        meta.put("status", result.getStatus());
        meta.put("progressPct", result.getProgressPct());
        meta.put("failReason", result.getFailReason());
        meta.put("resultPath", result.getResultPath());
        JsonNode preview = result.getResultPreview();
        if (preview != null && preview.isObject()) {
            preview.fields().forEachRemaining(e -> meta.put(e.getKey(), nodeValue(e.getValue())));
        }
        rows.add(meta);
        return rows;
    }

    private Object nodeValue(JsonNode node) {
        if (node == null || node.isNull()) {
            return null;
        }
        return node.isValueNode() ? node.asText() : node.toString();
    }

    private ExportFile exportCsv(CrawlerResultVO result, List<Map<String, Object>> rows) {
        Set<String> headers = collectHeaders(rows);
        StringBuilder sb = new StringBuilder();
        sb.append(String.join(",", headers.stream().map(this::escapeCsv).toList())).append('\n');
        for (Map<String, Object> row : rows) {
            List<String> cells = new ArrayList<>();
            for (String h : headers) {
                Object v = row.get(h);
                cells.add(escapeCsv(v == null ? "" : String.valueOf(v)));
            }
            sb.append(String.join(",", cells)).append('\n');
        }
        String filename = "crawler-result-" + result.getId() + ".csv";
        return new ExportFile(filename, "text/csv", sb.toString().getBytes(StandardCharsets.UTF_8));
    }

    private ExportFile exportExcel(CrawlerResultVO result, List<Map<String, Object>> rows) {
        Set<String> headers = collectHeaders(rows);
        try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("result");
            Row headerRow = sheet.createRow(0);
            int col = 0;
            for (String h : headers) {
                headerRow.createCell(col++).setCellValue(h);
            }
            int rowIdx = 1;
            for (Map<String, Object> row : rows) {
                Row dataRow = sheet.createRow(rowIdx++);
                int c = 0;
                for (String h : headers) {
                    Object v = row.get(h);
                    dataRow.createCell(c++).setCellValue(v == null ? "" : String.valueOf(v));
                }
            }
            workbook.write(out);
            String filename = "crawler-result-" + result.getId() + ".xlsx";
            return new ExportFile(filename,
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                    out.toByteArray());
        } catch (Exception ex) {
            throw new BizException("导出 Excel 失败: " + ex.getMessage());
        }
    }

    private Set<String> collectHeaders(List<Map<String, Object>> rows) {
        Set<String> headers = new LinkedHashSet<>();
        for (Map<String, Object> row : rows) {
            headers.addAll(row.keySet());
        }
        return headers;
    }

    private String escapeCsv(String value) {
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            return "\"" + value.replace("\"", "\"\"") + "\"";
        }
        return value;
    }

    /**
     * 导出文件。
     * <p>AI-GENERATED (Cursor)</p>
     */
    public record ExportFile(String filename, String contentType, byte[] content) {
    }
}
