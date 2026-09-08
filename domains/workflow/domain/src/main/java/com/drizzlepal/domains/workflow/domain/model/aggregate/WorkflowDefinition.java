package com.drizzlepal.domains.workflow.domain.model.aggregate;

import com.drizzlepal.domains.common.domain.model.aggregate.AbstractAuditableAggregate;
import com.drizzlepal.domains.workflow.domain.model.WorkflowGraph;
import com.drizzlepal.domains.workflow.domain.model.enums.WorkflowDefinitionStatus;
import com.drizzlepal.domains.workflow.domain.model.valueobject.WorkflowDefinitionId;

/** 流程定义聚合。 */
public class WorkflowDefinition extends AbstractAuditableAggregate {

    private final WorkflowDefinitionId id;

    private String code;

    private String name;

    private String description;

    private WorkflowDefinitionStatus status;

    private WorkflowGraph graph;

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

    /** 发布：图必须可用（非空且通过 DAG 校验），状态置为已发布。 */
    public void publish() {
        if (graph == null) {
            throw new com.drizzlepal.domains.workflow.domain.exception.WorkflowGraphException("图不能为空");
        }
        this.status = WorkflowDefinitionStatus.ENABLED;
    }

    /** 停用。 */
    public void disable() {
        this.status = WorkflowDefinitionStatus.DISABLED;
    }

    private String requireText(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
        return value;
    }
}