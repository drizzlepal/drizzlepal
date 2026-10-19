package com.drizzlepal.commons.ai.model;

import java.util.Map;

/**
 * 工具定义（传给 LLM 的 function 描述）。
 *
 * <p>
 * 遵循 OpenAI function calling 格式，各 adapter 负责转换为 provider 专有格式。
 * </p>
 */
public class ToolDefinition {

    /** 工具名称（唯一标识） */
    private String name;

    /** 工具描述（LLM 通过此描述决定何时调用） */
    private String description;

    /** 参数定义（JSON Schema 格式） */
    private ToolParameter parameters;

    public ToolDefinition() {}

    /**
     * 构造工具定义。
     *
     * @param name
     *        工具名称
     * @param description
     *        工具描述
     * @param parameters
     *        参数定义（JSON Schema）
     */
    public ToolDefinition(String name, String description, ToolParameter parameters) {
        this.name = name;
        this.description = description;
        this.parameters = parameters;
    }

    /**
     * 创建无参数工具定义。
     *
     * @param name
     *        工具名称
     * @param description
     *        工具描述
     */
    public static ToolDefinition noArgs(String name, String description) {
        return new ToolDefinition(name, description, ToolParameter.object(description, Map.of(), new String[0]));
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public ToolParameter getParameters() {
        return parameters;
    }

    public void setParameters(ToolParameter parameters) {
        this.parameters = parameters;
    }
}
