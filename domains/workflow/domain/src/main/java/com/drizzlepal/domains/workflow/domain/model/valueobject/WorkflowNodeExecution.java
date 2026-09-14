package com.drizzlepal.domains.workflow.domain.model.valueobject;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Map;

import com.drizzlepal.domains.workflow.domain.model.enums.WorkflowNodeExecutionStatus;
import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * 工作流节点执行记录（值对象，不可变）。
 */
public class WorkflowNodeExecution implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String nodeKey;
    private final String nodeName;
    private final String nodeType;
    private final Map<String, Object> nodeConfig;
    private final WorkflowNodeExecutionStatus status;
    private final Map<String, Object> output;
    private final String error;
    private final LocalDateTime startedAt;
    private final LocalDateTime finishedAt;

    /**
     * 构造工作流节点执行记录。
     *
     * @param nodeKey
     *        节点标识
     * @param nodeName
     *        节点名称
     * @param nodeType
     *        节点类型
     * @param nodeConfig
     *        节点配置
     * @param status
     *        执行状态
     * @param output
     *        输出结果
     * @param error
     *        错误信息
     * @param startedAt
     *        开始时间
     * @param finishedAt
     *        结束时间
     */
    @JsonCreator
    public WorkflowNodeExecution(@JsonProperty("nodeKey") String nodeKey, @JsonProperty("nodeName") String nodeName,
            @JsonProperty("nodeType") String nodeType, @JsonProperty("nodeConfig") Map<String, Object> nodeConfig,
            @JsonProperty("status") WorkflowNodeExecutionStatus status,
            @JsonProperty("output") Map<String, Object> output, @JsonProperty("error") String error,
            @JsonProperty("startedAt") LocalDateTime startedAt, @JsonProperty("finishedAt") LocalDateTime finishedAt) {
        this.nodeKey = nodeKey;
        this.nodeName = nodeName;
        this.nodeType = nodeType;
        this.nodeConfig = nodeConfig == null ? Map.of() : Map.copyOf(nodeConfig);
        this.status = status;
        this.output = output == null ? Map.of() : Map.copyOf(output);
        this.error = error;
        this.startedAt = startedAt;
        this.finishedAt = finishedAt;
    }

    // 静态工厂方法
    public static WorkflowNodeExecution createPending(String nodeKey, String nodeName, String nodeType,
            Map<String, Object> nodeConfig) {
        return new WorkflowNodeExecution(nodeKey, nodeName, nodeType, nodeConfig, WorkflowNodeExecutionStatus.PENDING,
                Map.of(), null, null, null);
    }

    public WorkflowNodeExecution markRunning() {
        return new WorkflowNodeExecution(nodeKey, nodeName, nodeType, nodeConfig, WorkflowNodeExecutionStatus.RUNNING,
                output, error, LocalDateTime.now(), finishedAt);
    }

    public WorkflowNodeExecution markSucceeded(Map<String, Object> output) {
        return new WorkflowNodeExecution(nodeKey, nodeName, nodeType, nodeConfig, WorkflowNodeExecutionStatus.SUCCEEDED,
                output, error, startedAt, LocalDateTime.now());
    }

    public WorkflowNodeExecution markFailed(String error) {
        return new WorkflowNodeExecution(nodeKey, nodeName, nodeType, nodeConfig, WorkflowNodeExecutionStatus.FAILED,
                output, error, startedAt, LocalDateTime.now());
    }

    public WorkflowNodeExecution markBlocked() {
        return new WorkflowNodeExecution(nodeKey, nodeName, nodeType, nodeConfig, WorkflowNodeExecutionStatus.BLOCKED,
                output, error, startedAt, finishedAt);
    }

    public WorkflowNodeExecution markCancelled() {
        return new WorkflowNodeExecution(nodeKey, nodeName, nodeType, nodeConfig, WorkflowNodeExecutionStatus.CANCELLED,
                output, error, startedAt, LocalDateTime.now());
    }

    // Getters
    public String getNodeKey() {
        return nodeKey;
    }

    public String getNodeName() {
        return nodeName;
    }

    public String getNodeType() {
        return nodeType;
    }

    public Map<String, Object> getNodeConfig() {
        return nodeConfig;
    }

    public WorkflowNodeExecutionStatus getStatus() {
        return status;
    }

    public Map<String, Object> getOutput() {
        return output;
    }

    public String getError() {
        return error;
    }

    public LocalDateTime getStartedAt() {
        return startedAt;
    }

    public LocalDateTime getFinishedAt() {
        return finishedAt;
    }
}