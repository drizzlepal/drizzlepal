package com.drizzlepal.commons.agent.tool;

import java.util.Map;

/**
 * 工具接口。
 *
 * <p>
 * 实现此接口即为一个可被 Agent 调用的工具。参数通过 JSON 字符串传入， 由 {@link ToolExecutor} 反序列化后调用。
 * </p>
 */
public interface Tool {

    /**
     * 工具名称（唯一标识）。
     */
    String name();

    /**
     * 工具描述（LLM 通过此描述决定何时调用）。
     */
    String description();

    /**
     * 执行工具。
     *
     * @param args
     *        参数 Map（已从 JSON 反序列化）
     * @return 执行结果字符串
     */
    String execute(Map<String, Object> args);
}
