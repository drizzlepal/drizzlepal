package com.drizzlepal.commons.agent.tool;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

import com.drizzlepal.commons.ai.model.ToolDefinition;

/**
 * 工具注册中心。
 *
 * <p>
 * 管理所有可用工具，提供名称查找和 LLM 工具定义导出。
 * </p>
 */
public class ToolRegistry {

    /** 工具映射，键为工具名称，值为工具实例。 */
    private final Map<String, Tool> tools = new LinkedHashMap<>();

    /**
     * 注册工具。
     *
     * @param tool
     *        工具实例
     */
    public void register(Tool tool) {
        tools.put(tool.name(), tool);
    }

    /**
     * 批量注册工具。
     *
     * @param toolList
     *        工具列表
     */
    public void registerAll(Tool... toolList) {
        for (Tool tool : toolList) {
            register(tool);
        }
    }

    /**
     * 按名称查找工具。
     *
     * @param name
     *        工具名称
     * @return 工具实例，未找到返回 null
     */
    public Tool get(String name) {
        return tools.get(name);
    }

    /**
     * 所有已注册工具。
     */
    public Collection<Tool> all() {
        return Collections.unmodifiableCollection(tools.values());
    }

    /**
     * 工具数量。
     */
    public int size() {
        return tools.size();
    }

    /**
     * 导出为 LLM 工具定义列表。
     *
     * @return 工具定义（传给 ChatRequest.tools）
     */
    public java.util.List<ToolDefinition> toDefinitions() {
        return tools.values().stream().map(t -> new ToolDefinition(t.name(), t.description(), null)).toList();
    }
}
