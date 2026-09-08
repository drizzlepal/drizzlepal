package com.drizzlepal.domains.workflow.application.command;

import com.drizzlepal.domains.common.application.command.AbstractApplicationCommand;
import com.drizzlepal.domains.workflow.domain.model.WorkflowGraph;

/** 创建流程定义命令。 */
public class CreateWorkflowDefinitionCommand extends AbstractApplicationCommand {

    private final String code;

    private final String name;

    private final String description;

    private final WorkflowGraph graph;

    public CreateWorkflowDefinitionCommand(String code, String name, String description, WorkflowGraph graph) {
        this.code = code;
        this.name = name;
        this.description = description;
        this.graph = graph;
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