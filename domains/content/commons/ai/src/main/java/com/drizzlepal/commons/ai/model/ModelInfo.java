package com.drizzlepal.commons.ai.model;

import java.util.List;

/**
 * 单个模型描述（provider 无关）。
 *
 * <p>
 * 支持从 models.dev 获取的完整元数据：上下文窗口、最大输出、能力标签、推理选项等。
 * </p>
 */
public class ModelInfo {

    /** provider 名称 */
    private String provider;

    /** 模型 ID */
    private String id;

    /** 显示名称 */
    private String displayName;

    /** 上下文窗口长度 */
    private Integer contextWindow;

    /** 最大输出 token */
    private Integer maxOutputTokens;

    /**
     * 能力标签（如 "tool_call", "reasoning", "vision", "image", "audio",
     * "structured_output"）
     */
    private List<String> capabilities;

    /** 推理选项类型（如 "toggle", "budget_tokens", "effort"） */
    private List<String> reasoningTypes;

    /** 知识截止日期（如 "2025-09"） */
    private String knowledgeCutoff;

    /** 模型所有者 */
    private String ownedBy;

    public ModelInfo() {}

    public ModelInfo(String provider, String id) {
        this.provider = provider;
        this.id = id;
    }

    public String getProvider() {
        return provider;
    }

    public void setProvider(String provider) {
        this.provider = provider;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public Integer getContextWindow() {
        return contextWindow;
    }

    public void setContextWindow(Integer contextWindow) {
        this.contextWindow = contextWindow;
    }

    public Integer getMaxOutputTokens() {
        return maxOutputTokens;
    }

    public void setMaxOutputTokens(Integer maxOutputTokens) {
        this.maxOutputTokens = maxOutputTokens;
    }

    public List<String> getCapabilities() {
        return capabilities;
    }

    public void setCapabilities(List<String> capabilities) {
        this.capabilities = capabilities;
    }

    public List<String> getReasoningTypes() {
        return reasoningTypes;
    }

    public void setReasoningTypes(List<String> reasoningTypes) {
        this.reasoningTypes = reasoningTypes;
    }

    public String getKnowledgeCutoff() {
        return knowledgeCutoff;
    }

    public void setKnowledgeCutoff(String knowledgeCutoff) {
        this.knowledgeCutoff = knowledgeCutoff;
    }

    public String getOwnedBy() {
        return ownedBy;
    }

    public void setOwnedBy(String ownedBy) {
        this.ownedBy = ownedBy;
    }

    /**
     * 是否支持指定能力。
     */
    public boolean hasCapability(String capability) {
        return capabilities != null && capabilities.contains(capability);
    }

    /**
     * 是否支持推理/思考链。
     */
    public boolean supportsReasoning() {
        return hasCapability("reasoning");
    }

    /**
     * 是否支持视觉/图片输入。
     */
    public boolean supportsVision() {
        return hasCapability("vision") || hasCapability("image");
    }

    /**
     * 是否支持工具调用。
     */
    public boolean supportsToolCall() {
        return hasCapability("tool_call");
    }
}
