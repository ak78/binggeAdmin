package com.bingge.admin.module.crawler.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;
import java.util.Map;

/**
 * AI 解析创建页表单请求。
 * <p>AI-GENERATED (Cursor)</p>
 */
public class AiParseRequest {

    @NotEmpty(message = "对话消息不能为空")
    @Valid
    private List<AiChatMessage> messages;

    private Map<String, Object> currentDraft;

    public List<AiChatMessage> getMessages() {
        return messages;
    }

    public void setMessages(List<AiChatMessage> messages) {
        this.messages = messages;
    }

    public Map<String, Object> getCurrentDraft() {
        return currentDraft;
    }

    public void setCurrentDraft(Map<String, Object> currentDraft) {
        this.currentDraft = currentDraft;
    }
}
