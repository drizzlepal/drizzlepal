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

    /**
     * 构造空聊天响应。
     */
    public ChatResponse() {}

    /**
     * 获取响应 ID。
     *
     * @return 响应 ID
     */
    public String getId() {
        return id;
    }

    /**
     * 设置响应 ID。
     *
     * @param id 响应 ID
     */
    public void setId(String id) {
        this.id = id;
    }

    /**
     * 获取模型名称。
     *
     * @return 模型名称
     */
    public String getModel() {
        return model;
    }

    /**
     * 设置模型名称。
     *
     * @param model 模型名称
     */
    public void setModel(String model) {
        this.model = model;
    }

    /**
     * 获取回复内容。
     *
     * @return 回复内容
     */
    public String getContent() {
        return content;
    }

    /**
     * 设置回复内容。
     *
     * @param content 回复内容
     */
    public void setContent(String content) {
        this.content = content;
    }

    /**
     * 获取推理/思考链内容。
     *
     * @return 推理/思考链内容
     */
    public String getReasoningContent() {
        return reasoningContent;
    }

    /**
     * 设置推理/思考链内容。
     *
     * @param reasoningContent 推理/思考链内容
     */
    public void setReasoningContent(String reasoningContent) {
        this.reasoningContent = reasoningContent;
    }

    /**
     * 获取结束原因。
     *
     * @return 结束原因
     */
    public String getFinishReason() {
        return finishReason;
    }

    /**
     * 设置结束原因。
     *
     * @param finishReason 结束原因
     */
    public void setFinishReason(String finishReason) {
        this.finishReason = finishReason;
    }

    /**
     * 获取 token 用量。
     *
     * @return token 用量
     */
    public Usage getUsage() {
        return usage;
    }

    /**
     * 设置 token 用量。
     *
     * @param usage token 用量
     */
    public void setUsage(Usage usage) {
        this.usage = usage;
    }

    /**
     * 获取原始响应。
     *
     * @return 原始响应
     */
    public Map<String, Object> getRaw() {
        return raw;
    }

    /**
     * 设置原始响应。
     *
     * @param raw 原始响应
     */
    public void setRaw(Map<String, Object> raw) {
        this.raw = raw;
    }

    /**
     * 获取工具调用列表。
     *
     * @return 工具调用列表
     */
    public java.util.List<ToolCallRequest> getToolCalls() {
        return toolCalls;
    }

    /**
     * 设置工具调用列表。
     *
     * @param toolCalls 工具调用列表
     */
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

        /** 构造空 token 用量。 */
        public Usage() {}

        /**
         * 获取提示词 Token 数。
         *
         * @return 提示词 Token 数
         */
        public int getPromptTokens() {
            return promptTokens;
        }

        /**
         * 设置提示词 Token 数。
         *
         * @param promptTokens 提示词 Token 数
         */
        public void setPromptTokens(int promptTokens) {
            this.promptTokens = promptTokens;
        }

        /**
         * 获取完成 Token 数。
         *
         * @return 完成 Token 数
         */
        public int getCompletionTokens() {
            return completionTokens;
        }

        /**
         * 设置完成 Token 数。
         *
         * @param completionTokens 完成 Token 数
         */
        public void setCompletionTokens(int completionTokens) {
            this.completionTokens = completionTokens;
        }

        /**
         * 获取总 Token 数。
         *
         * @return 总 Token 数
         */
        public int getTotalTokens() {
            return totalTokens;
        }

        /**
         * 设置总 Token 数。
         *
         * @param totalTokens 总 Token 数
         */
        public void setTotalTokens(int totalTokens) {
            this.totalTokens = totalTokens;
        }
    }
}
