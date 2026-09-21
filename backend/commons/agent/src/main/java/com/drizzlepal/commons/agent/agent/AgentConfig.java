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

    public AgentConfig() {}

    /**
     * 快速创建配置。
     *
     * @param provider
     *        provider 名称
     * @param model
     *        模型 ID
     */
    public AgentConfig(String provider, String model) {
        this.provider = provider;
        this.model = model;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getSystemPrompt() {
        return systemPrompt;
    }

    public void setSystemPrompt(String systemPrompt) {
        this.systemPrompt = systemPrompt;
    }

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

    public int getMaxIterations() {
        return maxIterations;
    }

    public void setMaxIterations(int maxIterations) {
        this.maxIterations = maxIterations;
    }

    public Integer getMaxTokens() {
        return maxTokens;
    }

    public void setMaxTokens(Integer maxTokens) {
        this.maxTokens = maxTokens;
    }

    public Double getTemperature() {
        return temperature;
    }

    public void setTemperature(Double temperature) {
        this.temperature = temperature;
    }

    public List<ToolDefinition> getExtraTools() {
        return extraTools;
    }

    public void addExtraTool(ToolDefinition tool) {
        extraTools.add(tool);
    }

    public Map<String, Object> getSessionMetadata() {
        return sessionMetadata;
    }
}
