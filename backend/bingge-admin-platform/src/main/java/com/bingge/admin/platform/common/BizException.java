package com.bingge.admin.platform.common;

/**
 * 业务异常。
 * <p>AI-GENERATED (Cursor)</p>
 */
public class BizException extends RuntimeException {

    private final int code;

    public BizException(String message) {
        this(-1, message);
    }

    public BizException(int code, String message) {
        super(message);
        this.code = code;
    }

    public int getCode() {
        return code;
    }
}
