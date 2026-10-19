package com.drizzlepal.commons.ai.model;

import java.util.List;
import java.util.Map;

/**
 * 统一聊天请求（provider 无关）。
 */
public class ChatRequest {

    /** provider 配置名，对应 drizzlepal.ai.providers.* 的 key */
    private String provider;

    /** 模型 ID（如 gpt-4o、claude-sonnet-4-20250514） */
    private String model;

    /** 聊天消息 */
    private List<ChatMessage> messages;

    /** 温度 */
    private Double temperature;

    /** 最大输出 token */
    private Integer maxTokens;

    /** top-p */
    private Double topP;

    /** 停止序列 */
    private List<String> stop;

    /** 是否流式 */
    private boolean stream;

    /** 推理努力程度（OpenAI o1/o3: low / medium / high） */
    private String reasoningEffort;

    /** 是否启用思考链（Anthropic extended thinking / Google thinking） */
    private Boolean enableThinking;

    /** 思考链 token 预算（Anthropic budget_tokens / Google thinkingBudget） */
    private Integer thinkingBudget;

    /** 扩展参数（provider 专有字段） */
    private Map<String, Object> extra;

    /** 工具定义列表（传给 LLM 的 function 描述） */
    private List<ToolDefinition> tools;

    public ChatRequest() {}

    public String getProvider() {
        return provider;
    }

    public void setProvider(String provider) {
        this.provider = provider;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public List<ChatMessage> getMessages() {
        return messages;
    }

    public void setMessages(List<ChatMessage> messages) {
        this.messages = messages;
    }

    public Double getTemperature() {
        return temperature;
    }

    public void setTemperature(Double temperature) {
        this.temperature = temperature;
    }

    public Integer getMaxTokens() {
        return maxTokens;
    }

    public void setMaxTokens(Integer maxTokens) {
        this.maxTokens = maxTokens;
    }

    public Double getTopP() {
        return topP;
    }

    public void setTopP(Double topP) {
        this.topP = topP;
    }

    public List<String> getStop() {
        return stop;
    }

    public void setStop(List<String> stop) {
        this.stop = stop;
    }

    public boolean isStream() {
        return stream;
    }

    public void setStream(boolean stream) {
        this.stream = stream;
    }

    public String getReasoningEffort() {
        return reasoningEffort;
    }

    public void setReasoningEffort(String reasoningEffort) {
        this.reasoningEffort = reasoningEffort;
    }

    public Boolean getEnableThinking() {
        return enableThinking;
    }

    public void setEnableThinking(Boolean enableThinking) {
        this.enableThinking = enableThinking;
    }

    public Integer getThinkingBudget() {
        return thinkingBudget;
    }

    public void setThinkingBudget(Integer thinkingBudget) {
        this.thinkingBudget = thinkingBudget;
    }

    public Map<String, Object> getExtra() {
        return extra;
    }

    public void setExtra(Map<String, Object> extra) {
        this.extra = extra;
    }

    public List<ToolDefinition> getTools() {
        return tools;
    }

    public void setTools(List<ToolDefinition> tools) {
        this.tools = tools;
    }
}
