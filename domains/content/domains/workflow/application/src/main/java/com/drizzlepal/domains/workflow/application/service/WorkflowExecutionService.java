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

    /**
     * 恢复实例执行（Checkpoint 续跑）。
     *
     * <p>
     * 供进程重启或异常中断后从持久化的节点状态继续推进：幂等，非终态实例可重复调用。 实例无阻塞审批点时直接推进到终态。
     * </p>
     *
     * @param instanceId
     *        实例标识
     * @return 恢复后的实例状态
     */
    WorkflowInstanceResult resume(String instanceId);
}