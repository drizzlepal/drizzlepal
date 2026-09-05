package com.drizzlepal.domains.taskcenter.application;

import java.util.List;
import java.util.UUID;

import com.drizzlepal.domains.common.application.service.AbstractApplicationService;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.common.domain.structure.Pageable;
import com.drizzlepal.domains.taskcenter.application.command.TriggerTaskExecutionCommand;
import com.drizzlepal.domains.taskcenter.application.port.TaskHandler;
import com.drizzlepal.domains.taskcenter.application.port.TaskHandlerRegistry;
import com.drizzlepal.domains.taskcenter.application.result.TaskExecutionResult;
import com.drizzlepal.domains.taskcenter.application.result.TaskLogResult;
import com.drizzlepal.domains.taskcenter.domain.exception.TaskDefinitionNotFoundException;
import com.drizzlepal.domains.taskcenter.domain.exception.TaskExecutionNotFoundException;
import com.drizzlepal.domains.taskcenter.domain.model.aggregate.TaskDefinition;
import com.drizzlepal.domains.taskcenter.domain.model.aggregate.TaskExecution;
import com.drizzlepal.domains.taskcenter.domain.model.aggregate.TaskLog;
import com.drizzlepal.domains.taskcenter.domain.model.enums.TaskExecutionStatus;
import com.drizzlepal.domains.taskcenter.domain.model.enums.TaskLogLevel;
import com.drizzlepal.domains.taskcenter.domain.model.enums.TaskTriggerSource;
import com.drizzlepal.domains.taskcenter.domain.model.valueobject.TaskExecutionId;
import com.drizzlepal.domains.taskcenter.domain.model.valueobject.TaskLogId;
import com.drizzlepal.domains.taskcenter.domain.repository.TaskDefinitionRepository;
import com.drizzlepal.domains.taskcenter.domain.repository.TaskExecutionRepository;
import com.drizzlepal.domains.taskcenter.domain.repository.TaskLogRepository;

/** 任务执行服务实现。 */
public class TaskExecutionServiceImpl extends AbstractApplicationService implements TaskExecutionService {

    private final TaskDefinitionRepository taskDefinitionRepository;
    private final TaskExecutionRepository taskExecutionRepository;
    private final TaskLogRepository taskLogRepository;
    private final TaskHandlerRegistry taskHandlerRegistry;
    private final DomainLogger domainLogger;

    public TaskExecutionServiceImpl(TaskDefinitionRepository taskDefinitionRepository,
            TaskExecutionRepository taskExecutionRepository, TaskLogRepository taskLogRepository,
            TaskHandlerRegistry taskHandlerRegistry, DomainLogger domainLogger) {
        this.taskDefinitionRepository = taskDefinitionRepository;
        this.taskExecutionRepository = taskExecutionRepository;
        this.taskLogRepository = taskLogRepository;
        this.taskHandlerRegistry = taskHandlerRegistry;
        this.domainLogger = domainLogger;
    }

    @Override
    public TaskExecutionResult trigger(TriggerTaskExecutionCommand command, String operatorId) {
        return run(command.getTaskDefinitionCode(), command.getRequestJson(), command.getTriggerSource(), operatorId);
    }

    @Override
    public TaskExecutionResult run(String taskDefinitionCode, String requestJson, String triggerSource,
            String operatorId) {
        TaskDefinition taskDefinition = taskDefinitionRepository.findByCode(taskDefinitionCode)
                .orElseThrow(() -> new TaskDefinitionNotFoundException(taskDefinitionCode));
        TaskHandler taskHandler = taskHandlerRegistry.getRequired(taskDefinition.getHandlerName());
        TaskExecution taskExecution = new TaskExecution(new TaskExecutionId(UUID.randomUUID().toString()),
                taskDefinition.getId(), taskDefinition.getCode(), parseTriggerSource(triggerSource), requestJson);
        taskExecution.setCreatedBy(operatorId);
        taskExecution.setUpdatedBy(operatorId);
        taskExecution.markRunning(null);
        taskExecutionRepository.save(taskExecution);
        taskLogRepository.save(new TaskLog(new TaskLogId(UUID.randomUUID().toString()), taskExecution.getId(),
                TaskLogLevel.INFO, "开始执行任务 " + taskDefinition.getCode()));
        try {
            taskHandler.execute(taskDefinition, taskExecution);
            taskExecution.markSuccess("{}");
            taskLogRepository.save(new TaskLog(new TaskLogId(UUID.randomUUID().toString()), taskExecution.getId(),
                    TaskLogLevel.INFO, "任务执行成功"));
        } catch (Exception ex) {
            taskExecution.markFailed(ex.getMessage());
            taskLogRepository.save(new TaskLog(new TaskLogId(UUID.randomUUID().toString()), taskExecution.getId(),
                    TaskLogLevel.ERROR, ex.getMessage()));
        }
        taskExecutionRepository.save(taskExecution);
        return toResult(taskExecution);
    }

    @Override
    public TaskExecutionResult findById(String id) {
        return toResult(taskExecutionRepository.findById(new TaskExecutionId(id))
                .orElseThrow(() -> new TaskExecutionNotFoundException(id)));
    }

    @Override
    public PageResult<TaskExecutionResult> page(Pageable pageable, String taskDefinitionCode, String status) {
        TaskExecutionStatus executionStatus = status == null || status.isBlank()
                ? null
                : TaskExecutionStatus.valueOf(status);
        PageResult<TaskExecution> result = taskExecutionRepository.page(pageable, taskDefinitionCode, executionStatus);
        return new PageResult<>(result.getRecords().stream().map(this::toResult).toList(), result.getTotal(),
                result.getPage(), result.getSize());
    }

    @Override
    public List<TaskLogResult> findLogsByExecutionId(String taskExecutionId) {
        return taskLogRepository.findByExecutionId(new TaskExecutionId(taskExecutionId)).stream().map(this::toResult)
                .toList();
    }

    @Override
    public void cancel(String executionId, String operatorId) {
        TaskExecution taskExecution = taskExecutionRepository.findById(new TaskExecutionId(executionId))
                .orElseThrow(() -> new TaskExecutionNotFoundException(executionId));
        taskExecution.markCanceled("已取消");
        taskExecutionRepository.save(taskExecution);
    }

    private TaskTriggerSource parseTriggerSource(String value) {
        if (value == null || value.isBlank()) {
            return TaskTriggerSource.MANUAL;
        }
        return TaskTriggerSource.valueOf(value);
    }

    private TaskExecutionResult toResult(TaskExecution execution) {
        return new TaskExecutionResult(execution.getId().getValue(), execution.getTaskDefinitionId().getValue(),
                execution.getTaskDefinitionCode(), execution.getTriggerSource(), execution.getStatus(),
                execution.getRequestJson(), execution.getResultJson(), execution.getErrorMessage(),
                execution.getProviderExecutionId(), execution.getStartAt(), execution.getEndAt(),
                execution.getDurationMillis(), execution.getRetryCount());
    }

    private TaskLogResult toResult(TaskLog taskLog) {
        return new TaskLogResult(taskLog.getId().getValue(), taskLog.getTaskExecutionId().getValue(),
                taskLog.getLevel(), taskLog.getMessage(), taskLog.getCreatedAt());
    }

}
