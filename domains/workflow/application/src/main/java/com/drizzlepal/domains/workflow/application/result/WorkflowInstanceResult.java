package com.drizzlepal.domains.workflow.application.result;

import com.drizzlepal.domains.workflow.domain.model.aggregate.WorkflowInstance;
import com.drizzlepal.domains.workflow.domain.model.enums.WorkflowInstanceStatus;
import com.drizzlepal.domains.workflow.domain.model.enums.WorkflowNodeExecutionStatus;
import com.drizzlepal.domains.workflow.domain.model.valueobject.WorkflowNodeExecution;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 工作流实例结果（用于 API 返回）。
 */
public class WorkflowInstanceResult implements Serializable {

    private static final long serialVersionUID = 1L;

    private final String id;
    private final String workflowDefinitionId;
    private final String code;
    private final String name;
    private final String triggerSource;
    private final String operatorId;
    private final WorkflowInstanceStatus status;
    private final Map<String, Object> graph;
    private final List<NodeExecutionResult> nodes;
    private final LocalDateTime startedAt;
    private final LocalDateTime finishedAt;

    /**
     * 构造工作流实例结果。
     *
     * @param instance
     *        工作流实例聚合根
     */
    public WorkflowInstanceResult(WorkflowInstance instance) {
        this.id = instance.getId();
        this.workflowDefinitionId = instance.getWorkflowDefinitionId();
        this.code = instance.getCode();
        this.name = instance.getName();
        this.triggerSource = instance.getTriggerSource() == null ? null : instance.getTriggerSource().name();
        this.operatorId = instance.getOperatorId();
        this.status = instance.getStatus();
        this.graph = buildGraphJson(instance);
        this.nodes = instance.getNodeExecutionList().stream().map(this::toNodeResult).collect(Collectors.toList());
        this.startedAt = instance.getStartedAt();
        this.finishedAt = instance.getFinishedAt();
    }

    private Map<String, Object> buildGraphJson(WorkflowInstance instance) {
        var graph = instance.getGraph();
        var nodesJson = graph.getNodes().stream().map(n -> Map.of("key", n.getKey(), "name", n.getName(), "type",
                n.getType().name(), "config", n.getConfig(), "x", n.getX(), "y", n.getY()))
                .collect(Collectors.toList());
        var edgesJson = graph.getEdges().stream().map(e -> Map.of("from", e.getFrom(), "to", e.getTo()))
                .collect(Collectors.toList());
        return Map.of("nodes", nodesJson, "edges", edgesJson);
    }

    private NodeExecutionResult toNodeResult(WorkflowNodeExecution exec) {
        return new NodeExecutionResult(exec.getNodeKey(), exec.getNodeName(), exec.getNodeType(), exec.getNodeConfig(),
                exec.getStatus(), exec.getOutput(), exec.getError(), exec.getStartedAt(), exec.getFinishedAt());
    }

    // Getters
    public String getId() {
        return id;
    }

    public String getWorkflowDefinitionId() {
        return workflowDefinitionId;
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public String getTriggerSource() {
        return triggerSource;
    }

    public String getOperatorId() {
        return operatorId;
    }

    public WorkflowInstanceStatus getStatus() {
        return status;
    }

    public Map<String, Object> getGraph() {
        return graph;
    }

    public List<NodeExecutionResult> getNodes() {
        return nodes;
    }

    public LocalDateTime getStartedAt() {
        return startedAt;
    }

    public LocalDateTime getFinishedAt() {
        return finishedAt;
    }

    public static class NodeExecutionResult implements Serializable {
        private static final long serialVersionUID = 1L;

        private final String nodeKey;
        private final String nodeName;
        private final String nodeType;
        private final Map<String, Object> nodeConfig;
        private final WorkflowNodeExecutionStatus status;
        private final Map<String, Object> output;
        private final String error;
        private final java.time.LocalDateTime startedAt;
        private final java.time.LocalDateTime finishedAt;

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
         * @param startedAt
         *        开始时间
         * @param finishedAt
         *        完成时间
         */
        public NodeExecutionResult(String nodeKey, String nodeName, String nodeType, Map<String, Object> nodeConfig,
                WorkflowNodeExecutionStatus status, Map<String, Object> output, String error,
                java.time.LocalDateTime startedAt, java.time.LocalDateTime finishedAt) {
            this.nodeKey = nodeKey;
            this.nodeName = nodeName;
            this.nodeType = nodeType;
            this.nodeConfig = nodeConfig == null ? Collections.emptyMap() : nodeConfig;
            this.status = status;
            this.output = output == null ? Collections.emptyMap() : output;
            this.error = error;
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

        public java.time.LocalDateTime getStartedAt() {
            return startedAt;
        }

        public java.time.LocalDateTime getFinishedAt() {
            return finishedAt;
        }
    }
}