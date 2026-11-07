package com.drizzlepal.commons.ai.model;

import java.util.Map;

/**
 * 统一聊天响应（provider 无关）。
 */
public class ChatResponse {

    /** 响应 ID */
    private String id;

    /** 模型 */
    private String model;

    /** 回复内容 */
    private String content;

    /** 推理/思考链内容（o1/o3 reasoning_content / Claude thinking / Gemini thought） */
    private String reasoningContent;

    /** 结束原因 */
    private String finishReason;

    /** token 用量 */
    private Usage usage;

    /** 原始响应（provider 专有字段） */
    private Map<String, Object> raw;

    /** 模型返回的工具调用列表（finish_reason=tool_calls 时有值） */
    private java.util.List<ToolCallRequest> toolCalls;

    public ChatResponse() {}

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public String getReasoningContent() {
        return reasoningContent;
    }

    public void setReasoningContent(String reasoningContent) {
        this.reasoningContent = reasoningContent;
    }

    public String getFinishReason() {
        return finishReason;
    }

    public void setFinishReason(String finishReason) {
        this.finishReason = finishReason;
    }

    public Usage getUsage() {
        return usage;
    }

    public void setUsage(Usage usage) {
        this.usage = usage;
    }

    public Map<String, Object> getRaw() {
        return raw;
    }

    public void setRaw(Map<String, Object> raw) {
        this.raw = raw;
    }

    public java.util.List<ToolCallRequest> getToolCalls() {
        return toolCalls;
    }

    public void setToolCalls(java.util.List<ToolCallRequest> toolCalls) {
        this.toolCalls = toolCalls;
    }

    /**
     * 是否包含工具调用。
     */
    public boolean hasToolCalls() {
        return toolCalls != null && !toolCalls.isEmpty();
    }

    /**
     * token 用量。
     */
    public static class Usage {

        /** 提示词 Token 数 */
        private int promptTokens;
        /** 完成 Token 数 */
        private int completionTokens;
        /** 总 Token 数 */
        private int totalTokens;

        public Usage() {}

        public int getPromptTokens() {
            return promptTokens;
        }

        public void setPromptTokens(int promptTokens) {
            this.promptTokens = promptTokens;
        }

        public int getCompletionTokens() {
            return completionTokens;
        }

        public void setCompletionTokens(int completionTokens) {
            this.completionTokens = completionTokens;
        }

        public int getTotalTokens() {
            return totalTokens;
        }

        public void setTotalTokens(int totalTokens) {
            this.totalTokens = totalTokens;
        }
    }
}
