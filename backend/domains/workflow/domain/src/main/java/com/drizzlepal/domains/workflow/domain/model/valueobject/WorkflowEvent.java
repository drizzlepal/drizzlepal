package com.drizzlepal.domains.workflow.domain.model.valueobject;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

import com.drizzlepal.domains.workflow.domain.model.enums.WorkflowEventType;

/**
 * 工作流执行事件（值对象，不可变）。
 *
 * <p>
 * 事件历史机制的核心载体：每一条事件描述「在什么时刻、针对哪个节点、发生了什么」。 事件被追加到
 * {@link com.drizzlepal.domains.workflow.domain.model.aggregate.WorkflowInstance}
 * 的事件列表， 持久化到实例的 {@code events} 列，并在把实例还原成可执行 {@code Map} 快照时暴露给上下文。
 * </p>
 */
public class WorkflowEvent implements Serializable {

    private static final long serialVersionUID = 1L;

    private final WorkflowEventType type;

    private final String nodeKey;

    private final String operatorId;

    private final LocalDateTime occurredAt;

    private final Map<String, Object> data;

    /**
     * 构造执行事件。
     *
     * @param type
     *        事件类型
     * @param nodeKey
     *        相关节点标识（可为 null，如实例级事件）
     * @param operatorId
     *        触发人/操作人标识（可为 null）
     * @param occurredAt
     *        发生时间，为 null 时取当前时间
     * @param data
     *        事件附加数据（如节点输出、错误原因、写回的上下文路径）
     */
    public WorkflowEvent(WorkflowEventType type, String nodeKey, String operatorId, LocalDateTime occurredAt,
            Map<String, Object> data) {
        this.type = Objects.requireNonNull(type, "事件类型不能为空");
        this.nodeKey = nodeKey;
        this.operatorId = operatorId;
        this.occurredAt = occurredAt == null ? LocalDateTime.now() : occurredAt;
        this.data = data == null ? Collections.emptyMap() : Collections.unmodifiableMap(new LinkedHashMap<>(data));
    }

    /**
     * 便捷构造：发生时间取当前时间。
     */
    public static WorkflowEvent of(WorkflowEventType type, String nodeKey, String operatorId,
            Map<String, Object> data) {
        return new WorkflowEvent(type, nodeKey, operatorId, LocalDateTime.now(), data);
    }

    /**
     * 便捷构造：无附加数据。
     */
    public static WorkflowEvent of(WorkflowEventType type, String nodeKey, String operatorId) {
        return new WorkflowEvent(type, nodeKey, operatorId, LocalDateTime.now(), Collections.emptyMap());
    }

    public WorkflowEventType getType() {
        return type;
    }

    public String getNodeKey() {
        return nodeKey;
    }

    public String getOperatorId() {
        return operatorId;
    }

    public LocalDateTime getOccurredAt() {
        return occurredAt;
    }

    public Map<String, Object> getData() {
        return data;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof WorkflowEvent that)) {
            return false;
        }
        return type == that.type && Objects.equals(nodeKey, that.nodeKey) && Objects.equals(operatorId, that.operatorId)
                && Objects.equals(occurredAt, that.occurredAt) && Objects.equals(data, that.data);
    }

    @Override
    public int hashCode() {
        return Objects.hash(type, nodeKey, operatorId, occurredAt, data);
    }

    @Override
    public String toString() {
        return "WorkflowEvent{" + type + (nodeKey == null ? "" : ", node=" + nodeKey) + ", at=" + occurredAt + "}";
    }
}
