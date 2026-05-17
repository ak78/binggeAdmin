package com.bingge.admin.platform.web;

import com.bingge.admin.platform.common.R;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;

/**
 * 平台健康检查接口。
 * <p>AI-GENERATED (Cursor)</p>
 */
@Tag(name = "平台")
@RestController
@RequestMapping("/api/platform")
public class PlatformHealthController {

    @Operation(summary = "平台健康检查")
    @GetMapping("/health")
    public R<Map<String, Object>> health() {
        return R.ok(Map.of(
                "status", "UP",
                "application", "binggeAdmin",
                "timestamp", Instant.now().toString()
        ));
    }
}
