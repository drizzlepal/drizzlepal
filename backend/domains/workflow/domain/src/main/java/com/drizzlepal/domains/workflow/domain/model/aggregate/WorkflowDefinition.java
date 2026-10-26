package com.drizzlepal.domains.workflow.domain.model.aggregate;

import com.drizzlepal.domains.common.domain.exception.IllegalStateTransitionException;
import com.drizzlepal.domains.common.domain.model.aggregate.AbstractAuditableAggregate;
import com.drizzlepal.domains.workflow.domain.exception.WorkflowGraphException;
import com.drizzlepal.domains.workflow.domain.model.WorkflowGraph;
import com.drizzlepal.domains.workflow.domain.model.enums.WorkflowDefinitionStatus;
import com.drizzlepal.domains.workflow.domain.model.valueobject.WorkflowDefinitionId;
import com.drizzlepal.domains.workflow.domain.port.WorkflowGraphValidatorPort;

/** 流程定义聚合。 */
public class WorkflowDefinition extends AbstractAuditableAggregate {

    private final WorkflowDefinitionId id;

    private String code;

    private String name;

    private String description;

    private WorkflowDefinitionStatus status;

    private WorkflowGraph graph;

    /**
     * 构造流程定义聚合。
     *
     * @param id          流程定义标识
     * @param code        流程编码
     * @param name        流程名称
     * @param description 流程描述
     * @param status      流程状态，默认 DRAFT
     * @param graph       流程图
     */
    public WorkflowDefinition(WorkflowDefinitionId id, String code, String name, String description,
            WorkflowDefinitionStatus status, WorkflowGraph graph) {
        this.id = id;
        this.code = requireText(code, "流程编码不能为空");
        this.name = requireText(name, "流程名称不能为空");
        this.description = description;
        this.status = status == null ? WorkflowDefinitionStatus.DRAFT : status;
        this.graph = graph;
    }

    public WorkflowDefinitionId getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = requireText(code, "流程编码不能为空");
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = requireText(name, "流程名称不能为空");
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public WorkflowDefinitionStatus getStatus() {
        return status;
    }

    public void setStatus(WorkflowDefinitionStatus status) {
        this.status = status;
    }

    public WorkflowGraph getGraph() {
        return graph;
    }

    public void setGraph(WorkflowGraph graph) {
        this.graph = graph;
    }

    /**
     * 发布：图必须可用（非空且通过静态分析校验），状态置为已发布。 仅 DRAFT/DISABLED 可迁移到 ENABLED；已发布视为幂等。
     */
    public void publish(WorkflowGraphValidatorPort validator) {
        if (status == WorkflowDefinitionStatus.ENABLED) {
            return;
        }
        requireTransitionTo(WorkflowDefinitionStatus.ENABLED);
        if (graph == null) {
            throw new WorkflowGraphException("图不能为空");
        }
        // 发布前静态分析：SCC 检测、环合法性、展开量估算
        validator.validateOrThrow(graph);
        long expanded = graph.estimateExpandedNodeCount();
        if (expanded > WorkflowGraph.MAX_EXPANDED_NODE_COUNT) {
            throw new WorkflowGraphException(
                    "流程展开量过大（估算 " + expanded + " 次节点执行，上限 " + WorkflowGraph.MAX_EXPANDED_NODE_COUNT + "），请降低循环次数或嵌套层级");
        }
        this.status = WorkflowDefinitionStatus.ENABLED;
    }

    /**
     * 停用：仅 ENABLED 可迁移到 DISABLED；已停用视为幂等。
     */
    public void disable() {
        if (status == WorkflowDefinitionStatus.DISABLED) {
            return;
        }
        requireTransitionTo(WorkflowDefinitionStatus.DISABLED);
        this.status = WorkflowDefinitionStatus.DISABLED;
    }

    private void requireTransitionTo(WorkflowDefinitionStatus target) {
        boolean allowed = switch (target) {
            case ENABLED -> status == WorkflowDefinitionStatus.DRAFT || status == WorkflowDefinitionStatus.DISABLED;
            case DISABLED -> status == WorkflowDefinitionStatus.ENABLED;
            case DRAFT -> false;
        };
        if (!allowed) {
            throw new IllegalStateTransitionException(
                    String.format("非法状态迁移：流程定义 %s 当前状态 %s 不允许迁移到 %s", id.getValue(), status, target));
        }
    }

    private String requireText(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
        return value;
    }
}