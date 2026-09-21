package com.drizzlepal.domains.workflow.infrastructure.service.impl;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;

import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.workflow.application.command.ApproveWorkflowNodeCommand;
import com.drizzlepal.domains.workflow.application.command.CancelWorkflowInstanceCommand;
import com.drizzlepal.domains.workflow.application.command.RunWorkflowDefinitionCommand;
import com.drizzlepal.domains.workflow.application.command.WorkflowInstancePageQuery;
import com.drizzlepal.domains.workflow.application.result.RunWorkflowResult;
import com.drizzlepal.domains.workflow.application.result.WorkflowInstanceResult;
import com.drizzlepal.domains.workflow.application.service.WorkflowExecutionService;
import com.drizzlepal.domains.workflow.domain.exception.WorkflowDefinitionNotEnabledException;
import com.drizzlepal.domains.workflow.domain.exception.WorkflowDefinitionNotFoundException;
import com.drizzlepal.domains.workflow.domain.exception.WorkflowInstanceNotFoundException;
import com.drizzlepal.domains.workflow.domain.model.aggregate.WorkflowInstance;
import com.drizzlepal.domains.workflow.domain.model.enums.WorkflowDefinitionStatus;
import com.drizzlepal.domains.workflow.domain.model.valueobject.WorkflowDefinitionId;
import com.drizzlepal.domains.workflow.domain.repository.WorkflowDefinitionRepository;
import com.drizzlepal.domains.workflow.domain.port.WorkflowInstanceRepository;
import com.drizzlepal.domains.workflow.infrastructure.run.WorkflowExecutor;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * 工作流执行应用服务实现。
 */
@Service
public class WorkflowExecutionServiceImpl implements WorkflowExecutionService {

    private final WorkflowDefinitionRepository workflowDefinitionRepository;
    private final WorkflowInstanceRepository workflowInstanceRepository;
    private final WorkflowExecutor workflowExecutor;

    // 本地运行中实例缓存（用于异步执行时的状态查询，实际生产建议用 Redis 分布式缓存）
    private final ConcurrentHashMap<String, WorkflowInstance> runningInstances = new ConcurrentHashMap<>();

    /**
     * 构造工作流执行应用服务实现。
     *
     * @param workflowDefinitionRepository
     *        流程定义仓储
     * @param workflowInstanceRepository
     *        工作流实例仓储
     * @param workflowExecutor
     *        工作流执行器
     */
    public WorkflowExecutionServiceImpl(WorkflowDefinitionRepository workflowDefinitionRepository,
            WorkflowInstanceRepository workflowInstanceRepository, WorkflowExecutor workflowExecutor) {
        this.workflowDefinitionRepository = workflowDefinitionRepository;
        this.workflowInstanceRepository = workflowInstanceRepository;
        this.workflowExecutor = workflowExecutor;
    }

    @Override
    @Transactional
    public RunWorkflowResult run(RunWorkflowDefinitionCommand command) {
        var definition = workflowDefinitionRepository
                .findById(new WorkflowDefinitionId(command.getWorkflowDefinitionId()))
                .orElseThrow(() -> new WorkflowDefinitionNotFoundException(command.getWorkflowDefinitionId()));
        if (definition.getStatus() != WorkflowDefinitionStatus.ENABLED) {
            throw new WorkflowDefinitionNotEnabledException("工作流定义未发布，无法运行");
        }
        WorkflowInstance instance = workflowInstanceRepository.save(WorkflowInstance.create(
                definition.getId().getValue(), definition.getCode(), definition.getName(), command.getTriggerSource(),
                command.getOperatorId(), definition.getGraph(), command.getInput()));
        runningInstances.put(instance.getId(), instance);
        afterCommit(() -> executeWorkflowAsync(instance.getId()));
        return new RunWorkflowResult(instance.getId(), instance.getStatus());
    }

    @Override
    @Transactional
    public WorkflowInstanceResult approve(ApproveWorkflowNodeCommand command) {
        WorkflowInstance instance = loadInstance(command.getInstanceId());
        instance.approveNodeExecution(command.getNodeKey(), command.isApprove(), command.getComment(),
                command.getOutput());
        instance.evaluateStatus();
        WorkflowInstance savedInstance = workflowInstanceRepository.save(instance);
        if (command.isApprove() && !savedInstance.isTerminal()) {
            runningInstances.put(savedInstance.getId(), savedInstance);
            afterCommit(() -> executeWorkflowAsync(savedInstance.getId()));
        }
        return new WorkflowInstanceResult(savedInstance);
    }

    @Override
    @Transactional
    public WorkflowInstanceResult cancel(CancelWorkflowInstanceCommand command) {
        WorkflowInstance instance = loadInstance(command.getInstanceId());
        instance.cancel();
        instance = workflowInstanceRepository.save(instance);
        runningInstances.remove(instance.getId());
        return new WorkflowInstanceResult(instance);
    }

    @Override
    public WorkflowInstanceResult getInstance(String instanceId) {
        return new WorkflowInstanceResult(loadInstance(instanceId));
    }

    @Override
    public WorkflowInstanceResult resume(String instanceId) {
        WorkflowInstance instance = loadInstance(instanceId);
        if (instance.isTerminal()) {
            return new WorkflowInstanceResult(instance);
        }
        workflowExecutor.execute(instance);
        WorkflowInstance saved = workflowInstanceRepository.save(instance);
        LogUtils.interfaceLog("工作流实例恢复执行 instanceId={} status={}", saved.getId(), saved.getStatus());
        return new WorkflowInstanceResult(saved);
    }

    @Override
    public PageResult<WorkflowInstanceResult> pageInstances(WorkflowInstancePageQuery query) {
        PageResult<WorkflowInstance> pageResult = workflowInstanceRepository.page(query, query.getCode(),
                query.getOperatorId(), query.getStatus());
        return new PageResult<>(
                pageResult.getRecords().stream().map(WorkflowInstanceResult::new)
                        .collect(java.util.stream.Collectors.toList()),
                pageResult.getTotal(), pageResult.getPage(), pageResult.getSize());
    }

    private WorkflowInstance loadInstance(String instanceId) {
        return workflowInstanceRepository.findById(instanceId)
                .orElseThrow(() -> new WorkflowInstanceNotFoundException(instanceId));
    }

    /**
     * 事务提交后再异步执行，避免异步线程读取到未提交数据。
     */
    private void afterCommit(Runnable task) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    CompletableFuture.runAsync(task);
                }
            });
        } else {
            CompletableFuture.runAsync(task);
        }
    }

    /**
     * 异步执行工作流。
     */
    private void executeWorkflowAsync(String instanceId) {
        try {
            var instance = runningInstances.get(instanceId);
            if (instance == null) {
                instance = loadInstance(instanceId);
            }
            workflowExecutor.execute(instance);
            workflowInstanceRepository.save(instance);
        } catch (Exception e) {
            LogUtils.error("工作流异步执行异常 instanceId={}", instanceId, e);
            workflowInstanceRepository.findById(instanceId).ifPresent(inst -> {
                inst.failInstance(e.getMessage());
                workflowInstanceRepository.save(inst);
            });
        } finally {
            runningInstances.remove(instanceId);
        }
    }
}