package com.drizzlepal.commons.agent.agent;

import java.util.Map;

import java.util.ArrayList;
import java.util.List;

import com.drizzlepal.commons.ai.model.ToolDefinition;

/**
 * Agent 配置。
 */
public class AgentConfig {

    /** Agent 名称 */
    private String name = "default-agent";

    /** 系统提示 */
    private String systemPrompt = "You are a helpful assistant.";

    /** AI provider 配置名（对应 AiProperties.providers 的 key） */
    private String provider;

    /** 模型 ID */
    private String model;

    /** 最大迭代次数（防止无限循环） */
    private int maxIterations = 20;

    /** 每次请求的最大输出 token */
    private Integer maxTokens;

    /** 温度 */
    private Double temperature;

    /** 额外的工具定义（不通过 ToolRegistry 注册，直接传给 LLM 的静态工具列表） */
    private final List<ToolDefinition> extraTools = new ArrayList<>();

    /** 会话元数据 */
    private final Map<String, Object> sessionMetadata = new java.util.LinkedHashMap<>();

    /** 构造Agent 配置。 */
    public AgentConfig() {}

    /** 快速创建配置。
     *
     * @param provider provider 名称
     * @param model    模型 ID
     */
    public AgentConfig(String provider, String model) {
        this.provider = provider;
        this.model = model;
    }

    /** 获取 Agent 名称。 */
    public String getName() {
        return name;
    }

    /** 设置 Agent 名称。 */
    public void setName(String name) {
        this.name = name;
    }

    /** 获取系统提示。 */
    public String getSystemPrompt() {
        return systemPrompt;
    }

    /** 设置系统提示。 */
    public void setSystemPrompt(String systemPrompt) {
        this.systemPrompt = systemPrompt;
    }

    /** 获取 AI provider 配置名。 */
    public String getProvider() {
        return provider;
    }

    /** 设置 AI provider 配置名。 */
    public void setProvider(String provider) {
        this.provider = provider;
    }

    /** 获取模型 ID。 */
    public String getModel() {
        return model;
    }

    /** 设置模型 ID。 */
    public void setModel(String model) {
        this.model = model;
    }

    /** 获取最大迭代次数。 */
    public int getMaxIterations() {
        return maxIterations;
    }

    /** 设置最大迭代次数。 */
    public void setMaxIterations(int maxIterations) {
        this.maxIterations = maxIterations;
    }

    /** 获取每次请求的最大输出 token。 */
    public Integer getMaxTokens() {
        return maxTokens;
    }

    /** 设置每次请求的最大输出 token。 */
    public void setMaxTokens(Integer maxTokens) {
        this.maxTokens = maxTokens;
    }

    /** 获取温度。 */
    public Double getTemperature() {
        return temperature;
    }

    /** 设置温度。 */
    public void setTemperature(Double temperature) {
        this.temperature = temperature;
    }

    /** 获取额外的工具定义列表。 */
    public List<ToolDefinition> getExtraTools() {
        return extraTools;
    }

    /** 添加额外的工具定义。 */
    public void addExtraTool(ToolDefinition tool) {
        extraTools.add(tool);
    }

    /** 获取会话元数据。 */
    public Map<String, Object> getSessionMetadata() {
        return sessionMetadata;
    }
}
