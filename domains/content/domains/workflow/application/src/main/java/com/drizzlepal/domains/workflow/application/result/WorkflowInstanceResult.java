package com.drizzlepal.domains.workflow.application.result;

import com.drizzlepal.domains.workflow.domain.model.aggregate.WorkflowInstance;
import com.drizzlepal.domains.workflow.domain.model.enums.WorkflowInstanceStatus;
import com.drizzlepal.domains.workflow.domain.model.valueobject.WorkflowNodeExecution;

import java.io.Serializable;
import java.time.LocalDateTime;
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
    private final Map<String, Object> input;
    private final Map<String, Object> variables;
    private final List<WorkflowEventResult> events;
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
        this.input = instance.getInput() == null ? Map.of() : instance.getInput();
        this.variables = instance.getVariables() == null ? Map.of() : instance.getVariables();
        this.events = instance.getEvents() == null
                ? List.of()
                : instance.getEvents().stream().map(this::toEventResult).collect(Collectors.toList());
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
                exec.getStatus(), exec.getOutput(), exec.getError(), exec.getAttempts(), exec.getStartedAt(),
                exec.getFinishedAt());
    }

    private WorkflowEventResult toEventResult(
            com.drizzlepal.domains.workflow.domain.model.valueobject.WorkflowEvent event) {
        return new WorkflowEventResult(event.getType().name(), event.getNodeKey(), event.getOccurredAt(),
                event.getData());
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

    public Map<String, Object> getInput() {
        return input;
    }

    public Map<String, Object> getVariables() {
        return variables;
    }

    public List<WorkflowEventResult> getEvents() {
        return events;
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
}
