package com.drizzlepal.domains.workflow.application.result;

import com.drizzlepal.domains.workflow.domain.model.enums.WorkflowNodeExecutionStatus;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Map;

/**
 * 节点执行结果（用于 API 返回）。
 */
public class NodeExecutionResult implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String nodeKey;
    private final String nodeName;
    private final String nodeType;
    private final Map<String, Object> nodeConfig;
    private final WorkflowNodeExecutionStatus status;
    private final Map<String, Object> output;
    private final String error;
    private final int attempts;
    private final LocalDateTime startedAt;
    private final LocalDateTime finishedAt;

    /**
     * 构造节点执行结果。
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
     *        输出数据
     * @param error
     *        错误信息
     * @param attempts
     *        重试次数
     * @param startedAt
     *        开始时间
     * @param finishedAt
     *        完成时间
     */
    public NodeExecutionResult(String nodeKey, String nodeName, String nodeType, Map<String, Object> nodeConfig,
            WorkflowNodeExecutionStatus status, Map<String, Object> output, String error, int attempts,
            LocalDateTime startedAt, LocalDateTime finishedAt) {
        this.nodeKey = nodeKey;
        this.nodeName = nodeName;
        this.nodeType = nodeType;
        this.nodeConfig = nodeConfig == null ? Collections.emptyMap() : nodeConfig;
        this.status = status;
        this.output = output == null ? Collections.emptyMap() : output;
        this.error = error;
        this.attempts = attempts;
        this.startedAt = startedAt;
        this.finishedAt = finishedAt;
    }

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

    public LocalDateTime getStartedAt() {
        return startedAt;
    }

    public LocalDateTime getFinishedAt() {
        return finishedAt;
    }
}
