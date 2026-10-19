package com.drizzlepal.domains.workflow.infrastructure.run;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.RecursiveAction;

import com.drizzlepal.domains.workflow.domain.model.aggregate.WorkflowInstance;
import com.drizzlepal.domains.workflow.domain.model.enums.WorkflowEventType;
import com.drizzlepal.domains.workflow.domain.model.enums.WorkflowNodeExecutionStatus;
import com.drizzlepal.domains.workflow.domain.model.valueobject.WorkflowEvent;

/**
 * 节点执行递归任务（支持环执行）。
 */
class NodeExecutionTask extends RecursiveAction {

    private static final long serialVersionUID = 1L;

    private final WorkflowExecutor executor;
    private final WorkflowInstance instance;
    private final String nodeKey;
    private final ExecutionPlan plan;

    /**
     * 构造节点执行递归任务。
     *
     * @param executor 工作流执行器
     * @param instance 工作流实例
     * @param nodeKey 节点标识
     * @param plan 执行计划
     */
    NodeExecutionTask(WorkflowExecutor executor, WorkflowInstance instance, String nodeKey, ExecutionPlan plan) {
        this.executor = executor;
        this.instance = instance;
        this.nodeKey = nodeKey;
        this.plan = plan;
    }

    @Override
    protected void compute() {
        instance.startNodeExecution(nodeKey);
        instance.recordEvent(WorkflowEvent.of(WorkflowEventType.NODE_STARTED, nodeKey, instance.getOperatorId()));

        Map<String, Object> config = new LinkedHashMap<>();
        try {
            config.putAll(instance.getNodeExecution(nodeKey).getNodeConfig());
            config.putAll(executor.resolveInputMapping(instance, nodeKey));

            Map<String, Object> output = executor.runNodeSafely(instance, nodeKey, config);

            if (instance.getNodeExecution(nodeKey).getStatus() != WorkflowNodeExecutionStatus.BLOCKED) {
                instance.completeNodeExecution(nodeKey, output);
                executor.applyOutputMapping(instance, nodeKey, output);
                instance.recordEvent(WorkflowEvent.of(WorkflowEventType.NODE_SUCCEEDED, nodeKey,
                        instance.getOperatorId(), Map.of("output", output)));

                List<RecursiveAction> nextTasks = executor.collectNextTasks(instance, nodeKey, plan);
                if (!nextTasks.isEmpty()) {
                    invokeAll(nextTasks.toArray(new RecursiveAction[0]));
                }
            }
        } catch (Throwable t) {
            executor.handleNodeFailure(instance, nodeKey, config, t);
            if (instance.canExecuteNode(nodeKey)) {
                invokeAll(new NodeExecutionTask(executor, instance, nodeKey, plan));
            }
        }
    }
}
