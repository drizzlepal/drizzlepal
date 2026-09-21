package com.drizzlepal.domains.workflow.domain.port;

import java.io.Serializable;
import java.util.List;
import java.util.Map;

/**
 * Agent 节点执行请求。
 *
 * <p>
 * 对应架构约定中的「Agent 节点＝固定工具 + 权限边界内的自由决策」：{@code allowedTools} 声明该节点允许调用的工具白名单，
 * {@code maxSteps} 限定决策步数上限，具体实现必须在这两条程序层边界内执行，不得越权调用白名单之外的能力。
 * </p>
 */
public class AgentExecutionRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String prompt;

    private final String systemPrompt;

    private final List<String> allowedTools;

    private final int maxSteps;

    private final Map<String, Object> metadata;

    /**
     * 构造 Agent 节点执行请求。
     *
     * @param prompt
     *        主提示词（已由执行器完成上下文模板替换，非空）
     * @param systemPrompt
     *        系统提示词，可为 null
     * @param allowedTools
     *        允许调用的工具白名单，可为 null（视为不开放工具）
     * @param maxSteps
     *        最大决策步数，默认 10
     * @param metadata
     *        附带元数据（如模型名），可为 null
     */
    public AgentExecutionRequest(String prompt, String systemPrompt, List<String> allowedTools, int maxSteps,
            Map<String, Object> metadata) {
        this.prompt = prompt == null ? "" : prompt;
        this.systemPrompt = systemPrompt;
        this.allowedTools = allowedTools == null ? List.of() : List.copyOf(allowedTools);
        this.maxSteps = maxSteps <= 0 ? 10 : maxSteps;
        this.metadata = metadata == null ? Map.of() : Map.copyOf(metadata);
    }

    public String getPrompt() {
        return prompt;
    }

    public String getSystemPrompt() {
        return systemPrompt;
    }

    public List<String> getAllowedTools() {
        return allowedTools;
    }

    public int getMaxSteps() {
        return maxSteps;
    }

    public Map<String, Object> getMetadata() {
        return metadata;
    }
}