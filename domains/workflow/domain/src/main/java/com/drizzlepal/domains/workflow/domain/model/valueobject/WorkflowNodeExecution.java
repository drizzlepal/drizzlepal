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
    private final int attempts;
    private final int iteration;
    private final String scopePath;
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
     * @param attempts
     *        已尝试执行次数（首次执行为 1，供重试计数）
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
            @JsonProperty("attempts") Integer attempts, @JsonProperty("startedAt") LocalDateTime startedAt,
            @JsonProperty("finishedAt") LocalDateTime finishedAt) {
        this(nodeKey, nodeName, nodeType, nodeConfig, status, output, error, attempts == null ? 0 : attempts, 0, null,
                startedAt, finishedAt);
    }

    /**
     * 完整构造函数（含 iteration 与 scopePath）。
     */
    public WorkflowNodeExecution(String nodeKey, String nodeName, String nodeType, Map<String, Object> nodeConfig,
            WorkflowNodeExecutionStatus status, Map<String, Object> output, String error, int attempts, int iteration,
            String scopePath, LocalDateTime startedAt, LocalDateTime finishedAt) {
        this.nodeKey = nodeKey;
        this.nodeName = nodeName;
        this.nodeType = nodeType;
        this.nodeConfig = nodeConfig == null ? Map.of() : Map.copyOf(nodeConfig);
        this.status = status;
        this.output = output == null ? Map.of() : Map.copyOf(output);
        this.error = error;
        this.attempts = attempts;
        this.iteration = iteration;
        this.scopePath = scopePath;
        this.startedAt = startedAt;
        this.finishedAt = finishedAt;
    }

    // 静态工厂方法
    public static WorkflowNodeExecution createPending(String nodeKey, String nodeName, String nodeType,
            Map<String, Object> nodeConfig) {
        return createPending(nodeKey, nodeName, nodeType, nodeConfig, 0, null);
    }

    /**
     * 创建待执行节点（用于循环体中的作用域节点）。
     */
    public static WorkflowNodeExecution createPending(String nodeKey, String nodeName, String nodeType,
            Map<String, Object> nodeConfig, int iteration, String scopePath) {
        return new WorkflowNodeExecution(nodeKey, nodeName, nodeType, nodeConfig, WorkflowNodeExecutionStatus.PENDING,
                Map.of(), null, 0, iteration, scopePath, null, null);
    }

    public WorkflowNodeExecution markRunning() {
        return new WorkflowNodeExecution(nodeKey, nodeName, nodeType, nodeConfig, WorkflowNodeExecutionStatus.RUNNING,
                output, error, attempts + 1, iteration, scopePath, LocalDateTime.now(), finishedAt);
    }

    public WorkflowNodeExecution markSucceeded(Map<String, Object> output) {
        return new WorkflowNodeExecution(nodeKey, nodeName, nodeType, nodeConfig, WorkflowNodeExecutionStatus.SUCCEEDED,
                output, error, attempts, iteration, scopePath, startedAt, LocalDateTime.now());
    }

    public WorkflowNodeExecution markFailed(String error) {
        return new WorkflowNodeExecution(nodeKey, nodeName, nodeType, nodeConfig, WorkflowNodeExecutionStatus.FAILED,
                output, error, attempts, iteration, scopePath, startedAt, LocalDateTime.now());
    }

    public WorkflowNodeExecution markBlocked() {
        return new WorkflowNodeExecution(nodeKey, nodeName, nodeType, nodeConfig, WorkflowNodeExecutionStatus.BLOCKED,
                output, error, attempts, iteration, scopePath, startedAt, finishedAt);
    }

    /**
     * 重置为待执行（失败重试用）：清空输出与错误、保留已尝试次数，等待下一次 markRunning 自增。
     */
    public WorkflowNodeExecution markPending() {
        return new WorkflowNodeExecution(nodeKey, nodeName, nodeType, nodeConfig, WorkflowNodeExecutionStatus.PENDING,
                Map.of(), null, attempts, iteration, scopePath, null, null);
    }

    public WorkflowNodeExecution markCancelled() {
        return new WorkflowNodeExecution(nodeKey, nodeName, nodeType, nodeConfig, WorkflowNodeExecutionStatus.CANCELLED,
                output, error, attempts, iteration, scopePath, startedAt, LocalDateTime.now());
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

    public int getAttempts() {
        return attempts;
    }

    public int getIteration() {
        return iteration;
    }

    public String getScopePath() {
        return scopePath;
    }

    public LocalDateTime getStartedAt() {
        return startedAt;
    }

    public LocalDateTime getFinishedAt() {
        return finishedAt;
    }
}