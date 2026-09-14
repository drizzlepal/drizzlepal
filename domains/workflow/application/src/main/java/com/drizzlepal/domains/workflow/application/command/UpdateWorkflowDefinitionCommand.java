package com.drizzlepal.domains.workflow.application.command;

import com.drizzlepal.domains.common.application.command.AbstractApplicationCommand;
import com.drizzlepal.domains.workflow.domain.model.WorkflowGraph;

/** 更新流程定义命令。 */
public class UpdateWorkflowDefinitionCommand extends AbstractApplicationCommand {

    private final String id;

    private final String code;

    private final String name;

    private final String description;

    private final WorkflowGraph graph;

    /**
     * 构造更新流程定义命令。
     *
     * @param id
     *        流程定义ID
     * @param code
     *        流程编码
     * @param name
     *        流程名称
     * @param description
     *        描述
     * @param graph
     *        流程图
     */
    public UpdateWorkflowDefinitionCommand(String id, String code, String name, String description,
            WorkflowGraph graph) {
        this.id = id;
        this.code = code;
        this.name = name;
        this.description = description;
        this.graph = graph;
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

    public WorkflowGraph getGraph() {
        return graph;
    }

}