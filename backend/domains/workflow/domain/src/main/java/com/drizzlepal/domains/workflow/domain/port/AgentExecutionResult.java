package com.drizzlepal.domains.workflow.domain.port;

import java.io.Serializable;
import java.util.Map;

/**
 * Agent 节点执行结果（单次请求的最终输出）。
 *
 * @see AgentExecutionPort#execute(AgentExecutionRequest)
 */
public class AgentExecutionResult implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String text;

    private final Map<String, Object> metadata;

    /**
     * 构造 Agent 执行结果。
     *
     * @param text
     *        最终输出文本，可为空串但不应为 null
     * @param metadata
     *        附带元数据（如模型名、耗时），可为 null
     */
    public AgentExecutionResult(String text, Map<String, Object> metadata) {
        this.text = text == null ? "" : text;
        this.metadata = metadata == null ? Map.of() : Map.copyOf(metadata);
    }

    public String getText() {
        return text;
    }

    public Map<String, Object> getMetadata() {
        return metadata;
    }
}