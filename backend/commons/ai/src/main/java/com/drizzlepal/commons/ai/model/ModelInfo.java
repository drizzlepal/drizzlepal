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

    /** 构造空模型描述。 */
    public ModelInfo() {}

    /**
     * 构造模型描述。
     *
     * @param provider provider 名称
     * @param id       模型 ID
     */
    public ModelInfo(String provider, String id) {
        this.provider = provider;
        this.id = id;
    }

    /**
     * 获取 provider 名称。
     *
     * @return provider 名称
     */
    public String getProvider() {
        return provider;
    }

    /**
     * 设置 provider 名称。
     *
     * @param provider provider 名称
     */
    public void setProvider(String provider) {
        this.provider = provider;
    }

    /**
     * 获取模型 ID。
     *
     * @return 模型 ID
     */
    public String getId() {
        return id;
    }

    /**
     * 设置模型 ID。
     *
     * @param id 模型 ID
     */
    public void setId(String id) {
        this.id = id;
    }

    /**
     * 获取显示名称。
     *
     * @return 显示名称
     */
    public String getDisplayName() {
        return displayName;
    }

    /**
     * 设置显示名称。
     *
     * @param displayName 显示名称
     */
    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    /**
     * 获取上下文窗口长度。
     *
     * @return 上下文窗口长度
     */
    public Integer getContextWindow() {
        return contextWindow;
    }

    /**
     * 设置上下文窗口长度。
     *
     * @param contextWindow 上下文窗口长度
     */
    public void setContextWindow(Integer contextWindow) {
        this.contextWindow = contextWindow;
    }

    /**
     * 获取最大输出 token。
     *
     * @return 最大输出 token
     */
    public Integer getMaxOutputTokens() {
        return maxOutputTokens;
    }

    /**
     * 设置最大输出 token。
     *
     * @param maxOutputTokens 最大输出 token
     */
    public void setMaxOutputTokens(Integer maxOutputTokens) {
        this.maxOutputTokens = maxOutputTokens;
    }

    /**
     * 获取能力标签列表。
     *
     * @return 能力标签列表
     */
    public List<String> getCapabilities() {
        return capabilities;
    }

    /**
     * 设置能力标签列表。
     *
     * @param capabilities 能力标签列表
     */
    public void setCapabilities(List<String> capabilities) {
        this.capabilities = capabilities;
    }

    /**
     * 获取推理选项类型列表。
     *
     * @return 推理选项类型列表
     */
    public List<String> getReasoningTypes() {
        return reasoningTypes;
    }

    /**
     * 设置推理选项类型列表。
     *
     * @param reasoningTypes 推理选项类型列表
     */
    public void setReasoningTypes(List<String> reasoningTypes) {
        this.reasoningTypes = reasoningTypes;
    }

    /**
     * 获取知识截止日期。
     *
     * @return 知识截止日期
     */
    public String getKnowledgeCutoff() {
        return knowledgeCutoff;
    }

    /**
     * 设置知识截止日期。
     *
     * @param knowledgeCutoff 知识截止日期
     */
    public void setKnowledgeCutoff(String knowledgeCutoff) {
        this.knowledgeCutoff = knowledgeCutoff;
    }

    /**
     * 获取模型所有者。
     *
     * @return 模型所有者
     */
    public String getOwnedBy() {
        return ownedBy;
    }

    /**
     * 设置模型所有者。
     *
     * @param ownedBy 模型所有者
     */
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
