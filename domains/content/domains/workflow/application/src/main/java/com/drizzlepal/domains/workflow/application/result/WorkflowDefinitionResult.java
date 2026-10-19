package com.drizzlepal.domains.workflow.application.result;

import java.time.LocalDateTime;

import com.drizzlepal.domains.common.application.result.AbstractApplicationResult;
import com.drizzlepal.domains.workflow.domain.model.WorkflowGraph;
import com.drizzlepal.domains.workflow.domain.model.enums.WorkflowDefinitionStatus;

/** 流程定义结果。 */
public class WorkflowDefinitionResult extends AbstractApplicationResult {

    private final String id;

    private final String code;

    private final String name;

    private final String description;

    private final WorkflowDefinitionStatus status;

    private final WorkflowGraph graph;

    private final LocalDateTime createdAt;

    private final LocalDateTime updatedAt;

    /**
     * 构造流程定义结果。
     *
     * @param id
     *        流程定义ID
     * @param code
     *        流程编码
     * @param name
     *        流程名称
     * @param description
     *        描述
     * @param status
     *        流程状态
     * @param graph
     *        流程图
     * @param createdAt
     *        创建时间
     * @param updatedAt
     *        更新时间
     */
    public WorkflowDefinitionResult(String id, String code, String name, String description,
            WorkflowDefinitionStatus status, WorkflowGraph graph, LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.id = id;
        this.code = code;
        this.name = name;
        this.description = description;
        this.status = status;
        this.graph = graph;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public String getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public WorkflowDefinitionStatus getStatus() {
        return status;
    }

    public WorkflowGraph getGraph() {
        return graph;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

}