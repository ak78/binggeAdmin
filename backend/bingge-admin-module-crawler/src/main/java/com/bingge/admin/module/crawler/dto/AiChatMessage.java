package com.bingge.admin.module.crawler.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * AI 对话消息。
 * <p>AI-GENERATED (Cursor)</p>
 */
public class AiChatMessage {

    @NotBlank
    private String role;

    @NotBlank
    private String content;

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }
}
