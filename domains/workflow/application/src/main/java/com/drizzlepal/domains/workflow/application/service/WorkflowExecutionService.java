package com.drizzlepal.domains.workflow.application.service;

import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.workflow.application.command.ApproveWorkflowNodeCommand;
import com.drizzlepal.domains.workflow.application.command.CancelWorkflowInstanceCommand;
import com.drizzlepal.domains.workflow.application.command.RunWorkflowDefinitionCommand;
import com.drizzlepal.domains.workflow.application.command.WorkflowInstancePageQuery;
import com.drizzlepal.domains.workflow.application.result.RunWorkflowResult;
import com.drizzlepal.domains.workflow.application.result.WorkflowInstanceResult;

/**
 * 工作流执行应用服务。
 */
public interface WorkflowExecutionService {

    /**
     * 触发工作流运行。
     */
    RunWorkflowResult run(RunWorkflowDefinitionCommand command);

    /**
     * 审批节点。
     */
    WorkflowInstanceResult approve(ApproveWorkflowNodeCommand command);

    /**
     * 取消实例。
     */
    WorkflowInstanceResult cancel(CancelWorkflowInstanceCommand command);

    /**
     * 查询实例详情。
     */
    WorkflowInstanceResult getInstance(String instanceId);

    /**
     * 分页查询实例。
     */
    PageResult<WorkflowInstanceResult> pageInstances(WorkflowInstancePageQuery query);
}