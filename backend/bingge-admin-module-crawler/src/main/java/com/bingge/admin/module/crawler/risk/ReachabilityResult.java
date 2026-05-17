package com.bingge.admin.module.crawler.risk;

/**
 * URL 可达性检查结果。
 * <p>AI-GENERATED (Cursor)</p>
 */
public class ReachabilityResult {

    private final boolean reachable;
    private final String message;

    public ReachabilityResult(boolean reachable, String message) {
        this.reachable = reachable;
        this.message = message;
    }

    public boolean isReachable() {
        return reachable;
    }

    public String getMessage() {
        return message;
    }
}
