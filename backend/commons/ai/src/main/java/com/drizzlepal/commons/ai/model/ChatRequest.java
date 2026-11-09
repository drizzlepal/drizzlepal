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

    /** 构造空聊天请求。 */
    public ChatRequest() {}

    /**
     * 获取 provider 配置名。
     *
     * @return provider 配置名
     */
    public String getProvider() {
        return provider;
    }

    /**
     * 设置 provider 配置名。
     *
     * @param provider provider 配置名
     */
    public void setProvider(String provider) {
        this.provider = provider;
    }

    /**
     * 获取模型 ID。
     *
     * @return 模型 ID
     */
    public String getModel() {
        return model;
    }

    /**
     * 设置模型 ID。
     *
     * @param model 模型 ID
     */
    public void setModel(String model) {
        this.model = model;
    }

    /**
     * 获取聊天消息列表。
     *
     * @return 聊天消息列表
     */
    public List<ChatMessage> getMessages() {
        return messages;
    }

    /**
     * 设置聊天消息列表。
     *
     * @param messages 聊天消息列表
     */
    public void setMessages(List<ChatMessage> messages) {
        this.messages = messages;
    }

    /**
     * 获取温度。
     *
     * @return 温度
     */
    public Double getTemperature() {
        return temperature;
    }

    /**
     * 设置温度。
     *
     * @param temperature 温度
     */
    public void setTemperature(Double temperature) {
        this.temperature = temperature;
    }

    /**
     * 获取最大输出 token。
     *
     * @return 最大输出 token
     */
    public Integer getMaxTokens() {
        return maxTokens;
    }

    /**
     * 设置最大输出 token。
     *
     * @param maxTokens 最大输出 token
     */
    public void setMaxTokens(Integer maxTokens) {
        this.maxTokens = maxTokens;
    }

    /**
     * 获取 top-p。
     *
     * @return top-p
     */
    public Double getTopP() {
        return topP;
    }

    /**
     * 设置 top-p。
     *
     * @param topP top-p
     */
    public void setTopP(Double topP) {
        this.topP = topP;
    }

    /**
     * 获取停止序列。
     *
     * @return 停止序列
     */
    public List<String> getStop() {
        return stop;
    }

    /**
     * 设置停止序列。
     *
     * @param stop 停止序列
     */
    public void setStop(List<String> stop) {
        this.stop = stop;
    }

    /**
     * 是否流式。
     *
     * @return 是否流式
     */
    public boolean isStream() {
        return stream;
    }

    /**
     * 设置是否流式。
     *
     * @param stream 是否流式
     */
    public void setStream(boolean stream) {
        this.stream = stream;
    }

    /**
     * 获取推理努力程度。
     *
     * @return 推理努力程度
     */
    public String getReasoningEffort() {
        return reasoningEffort;
    }

    /**
     * 设置推理努力程度。
     *
     * @param reasoningEffort 推理努力程度
     */
    public void setReasoningEffort(String reasoningEffort) {
        this.reasoningEffort = reasoningEffort;
    }

    /**
     * 是否启用思考链。
     *
     * @return 是否启用思考链
     */
    public Boolean getEnableThinking() {
        return enableThinking;
    }

    /**
     * 设置是否启用思考链。
     *
     * @param enableThinking 是否启用思考链
     */
    public void setEnableThinking(Boolean enableThinking) {
        this.enableThinking = enableThinking;
    }

    /**
     * 获取思考链 token 预算。
     *
     * @return 思考链 token 预算
     */
    public Integer getThinkingBudget() {
        return thinkingBudget;
    }

    /**
     * 设置思考链 token 预算。
     *
     * @param thinkingBudget 思考链 token 预算
     */
    public void setThinkingBudget(Integer thinkingBudget) {
        this.thinkingBudget = thinkingBudget;
    }

    /**
     * 获取扩展参数。
     *
     * @return 扩展参数
     */
    public Map<String, Object> getExtra() {
        return extra;
    }

    /**
     * 设置扩展参数。
     *
     * @param extra 扩展参数
     */
    public void setExtra(Map<String, Object> extra) {
        this.extra = extra;
    }

    /**
     * 获取工具定义列表。
     *
     * @return 工具定义列表
     */
    public List<ToolDefinition> getTools() {
        return tools;
    }

    /**
     * 设置工具定义列表。
     *
     * @param tools 工具定义列表
     */
    public void setTools(List<ToolDefinition> tools) {
        this.tools = tools;
    }
}
