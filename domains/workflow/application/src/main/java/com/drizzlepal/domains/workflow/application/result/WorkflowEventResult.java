package com.drizzlepal.domains.workflow.application.result;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Map;

/**
 * 工作流事件结果（用于 API 返回）。
 */
public class WorkflowEventResult implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String type;
    private final String nodeKey;
    private final LocalDateTime occurredAt;
    private final Map<String, Object> data;

    /**
     * 构造工作流事件结果。
     *
     * @param type
     *        事件类型
     * @param nodeKey
     *        节点标识
     * @param occurredAt
     *        发生时间
     * @param data
     *        事件数据
     */
    public WorkflowEventResult(String type, String nodeKey, LocalDateTime occurredAt, Map<String, Object> data) {
        this.type = type;
        this.nodeKey = nodeKey;
        this.occurredAt = occurredAt;
        this.data = data == null ? Map.of() : data;
    }

    public String getType() {
        return type;
    }

    public String getNodeKey() {
        return nodeKey;
    }

    public LocalDateTime getOccurredAt() {
        return occurredAt;
    }

    public Map<String, Object> getData() {
        return data;
    }
}
