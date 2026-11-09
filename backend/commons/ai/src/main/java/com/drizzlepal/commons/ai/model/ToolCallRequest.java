package com.drizzlepal.commons.ai.model;

/**
 * 模型返回的工具调用请求。
 *
 * <p>
 * LLM 在响应中通过 tool_calls 指示需要调用的工具。 调用方执行工具后，需将结果作为 TOOL 角色消息回传。
 * </p>
 */
public class ToolCallRequest {

    /** 工具调用 ID（用于关联调用与结果） */
    private String id;

    /** 工具名称 */
    private String name;

    /** 工具参数（JSON 字符串） */
    private String arguments;

    /** 构造空工具调用请求。 */
    public ToolCallRequest() {}

    /**
     * 构造工具调用请求。
     *
     * @param id
     *        调用 ID
     * @param name
     *        工具名称
     * @param arguments
     *        参数 JSON
     */
    public ToolCallRequest(String id, String name, String arguments) {
        this.id = id;
        this.name = name;
        this.arguments = arguments;
    }

    /**
     * 获取工具调用 ID。
     *
     * @return 工具调用 ID
     */
    public String getId() {
        return id;
    }

    /**
     * 设置工具调用 ID。
     *
     * @param id 工具调用 ID
     */
    public void setId(String id) {
        this.id = id;
    }

    /**
     * 获取工具名称。
     *
     * @return 工具名称
     */
    public String getName() {
        return name;
    }

    /**
     * 设置工具名称。
     *
     * @param name 工具名称
     */
    public void setName(String name) {
        this.name = name;
    }

    /**
     * 获取工具参数 JSON。
     *
     * @return 工具参数 JSON
     */
    public String getArguments() {
        return arguments;
    }

    /**
     * 设置工具参数 JSON。
     *
     * @param arguments 工具参数 JSON
     */
    public void setArguments(String arguments) {
        this.arguments = arguments;
    }

    @Override
    public String toString() {
        return "ToolCallRequest{id='" + id + "', name='" + name + "', arguments='" + arguments + "'}";
    }
}
