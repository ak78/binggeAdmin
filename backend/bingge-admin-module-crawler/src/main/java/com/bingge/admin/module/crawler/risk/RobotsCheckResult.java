package com.bingge.admin.module.crawler.risk;

/**
 * robots.txt 检查结果。
 * <p>AI-GENERATED (Cursor)</p>
 */
public class RobotsCheckResult {

    private final boolean blocked;
    private final String message;

    public RobotsCheckResult(boolean blocked, String message) {
        this.blocked = blocked;
        this.message = message;
    }

    public boolean isBlocked() {
        return blocked;
    }

    public String getMessage() {
        return message;
    }
}
