package com.drizzlepal.domains.taskcenter.application;

import java.util.UUID;

import com.drizzlepal.domains.common.application.service.AbstractApplicationService;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.common.domain.structure.Pageable;
import com.drizzlepal.domains.taskcenter.application.command.CreateTaskDefinitionCommand;
import com.drizzlepal.domains.taskcenter.application.command.UpdateTaskDefinitionCommand;
import com.drizzlepal.domains.taskcenter.application.result.TaskDefinitionResult;
import com.drizzlepal.domains.taskcenter.domain.exception.TaskDefinitionCodeDuplicateException;
import com.drizzlepal.domains.taskcenter.domain.exception.TaskDefinitionNotFoundException;
import com.drizzlepal.domains.taskcenter.domain.model.aggregate.TaskDefinition;
import com.drizzlepal.domains.taskcenter.domain.model.valueobject.TaskDefinitionId;
import com.drizzlepal.domains.taskcenter.domain.port.SchedulerProvider;
import com.drizzlepal.domains.taskcenter.domain.repository.TaskDefinitionRepository;

/** 任务模板管理实现。 */
public class TaskDefinitionAdminServiceImpl extends AbstractApplicationService implements TaskDefinitionAdminService {

    private final TaskDefinitionRepository taskDefinitionRepository;
    private final SchedulerProviderRegistry schedulerProviderRegistry;
    private final DomainLogger domainLogger;

    public TaskDefinitionAdminServiceImpl(TaskDefinitionRepository taskDefinitionRepository,
            SchedulerProviderRegistry schedulerProviderRegistry, DomainLogger domainLogger) {
        this.taskDefinitionRepository = taskDefinitionRepository;
        this.schedulerProviderRegistry = schedulerProviderRegistry;
        this.domainLogger = domainLogger;
    }

    @Override
    public TaskDefinitionResult create(CreateTaskDefinitionCommand command, String operatorId) {
        ensureCodeUnique(command.getCode(), null);
        TaskDefinition taskDefinition = new TaskDefinition(new TaskDefinitionId(UUID.randomUUID().toString()),
                command.getCode(), command.getName(), command.getDescription(), command.getTaskType(),
                command.getCronExpression(), command.getHandlerName(), command.getParameterJson(),
                command.getTimeoutSeconds(), command.getMaxRetries(), command.getRetryIntervalSeconds(),
                command.isEnabled(), command.getProviderType());
        taskDefinition.setCreatedBy(operatorId);
        taskDefinition.setUpdatedBy(operatorId);
        taskDefinition = taskDefinitionRepository.save(taskDefinition);
        registerWithProvider(taskDefinition);
        domainLogger.operation("创建任务模板 code={} name={} provider={}", taskDefinition.getCode(), taskDefinition.getName(),
                taskDefinition.getProviderType());
        return toResult(taskDefinition);
    }

    @Override
    public TaskDefinitionResult update(UpdateTaskDefinitionCommand command, String operatorId) {
        TaskDefinition taskDefinition = taskDefinitionRepository.findById(new TaskDefinitionId(command.getId()))
                .orElseThrow(() -> new TaskDefinitionNotFoundException(command.getId()));
        ensureCodeUnique(command.getCode(), taskDefinition.getId());
        taskDefinition.setCode(command.getCode());
        taskDefinition.setName(command.getName());
        taskDefinition.setDescription(command.getDescription());
        taskDefinition.setTaskType(command.getTaskType());
        taskDefinition.setCronExpression(command.getCronExpression());
        taskDefinition.setHandlerName(command.getHandlerName());
        taskDefinition.setParameterJson(command.getParameterJson());
        taskDefinition.setTimeoutSeconds(command.getTimeoutSeconds());
        taskDefinition.setMaxRetries(command.getMaxRetries());
        taskDefinition.setRetryIntervalSeconds(command.getRetryIntervalSeconds());
        taskDefinition.setEnabled(command.isEnabled());
        taskDefinition.setProviderType(command.getProviderType());
        taskDefinition.setUpdatedBy(operatorId);
        taskDefinition = taskDefinitionRepository.save(taskDefinition);
        registerWithProvider(taskDefinition);
        domainLogger.operation("更新任务模板 id={} code={} provider={}", taskDefinition.getId().getValue(),
                taskDefinition.getCode(), taskDefinition.getProviderType());
        return toResult(taskDefinition);
    }

    @Override
    public TaskDefinitionResult findById(String id) {
        return toResult(taskDefinitionRepository.findById(new TaskDefinitionId(id))
                .orElseThrow(() -> new TaskDefinitionNotFoundException(id)));
    }

    @Override
    public PageResult<TaskDefinitionResult> page(Pageable pageable, String keyword, String operatorId) {
        PageResult<TaskDefinition> result = taskDefinitionRepository.page(pageable, keyword, null, null);
        return new PageResult<>(result.getRecords().stream().map(this::toResult).toList(), result.getTotal(),
                result.getPage(), result.getSize());
    }

    @Override
    public void delete(String id, String operatorId) {
        TaskDefinition taskDefinition = taskDefinitionRepository.findById(new TaskDefinitionId(id))
                .orElseThrow(() -> new TaskDefinitionNotFoundException(id));
        schedulerProviderRegistry.getRequired(taskDefinition.getProviderType()).unregister(taskDefinition);
        taskDefinitionRepository.deleteById(taskDefinition.getId());
        domainLogger.operation("删除任务模板 id={} code={}", id, taskDefinition.getCode());
    }

    private void ensureCodeUnique(String code, TaskDefinitionId id) {
        if (taskDefinitionRepository.existsByCodeAndIdNot(code, id)) {
            throw new TaskDefinitionCodeDuplicateException(code);
        }
    }

    private void registerWithProvider(TaskDefinition taskDefinition) {
        SchedulerProvider provider = schedulerProviderRegistry.getRequired(taskDefinition.getProviderType());
        if (!provider.supportedTaskTypes().contains(taskDefinition.getTaskType())) {
            throw new com.drizzlepal.domains.taskcenter.domain.exception.UnsupportedTaskTypeException(
                    taskDefinition.getTaskType(), provider.getProviderType().name());
        }
        String providerTaskId = taskDefinition.getProviderTaskId();
        if (providerTaskId == null || providerTaskId.isBlank()) {
            providerTaskId = provider.register(taskDefinition);
        } else {
            providerTaskId = provider.update(taskDefinition);
        }
        taskDefinition.setProviderTaskId(providerTaskId);
        taskDefinitionRepository.save(taskDefinition);
    }

    private TaskDefinitionResult toResult(TaskDefinition taskDefinition) {
        return new TaskDefinitionResult(taskDefinition.getId().getValue(), taskDefinition.getCode(),
                taskDefinition.getName(), taskDefinition.getDescription(), taskDefinition.getTaskType(),
                taskDefinition.getCronExpression(), taskDefinition.getHandlerName(), taskDefinition.getParameterJson(),
                taskDefinition.getTimeoutSeconds(), taskDefinition.getMaxRetries(),
                taskDefinition.getRetryIntervalSeconds(), taskDefinition.isEnabled(), taskDefinition.getProviderType(),
                taskDefinition.getProviderTaskId());
    }

}
