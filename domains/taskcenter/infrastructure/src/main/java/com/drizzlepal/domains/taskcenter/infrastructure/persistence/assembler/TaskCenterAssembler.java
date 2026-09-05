package com.drizzlepal.domains.taskcenter.infrastructure.persistence.assembler;

import org.springframework.stereotype.Component;

import com.drizzlepal.domains.common.infrastructure.assembler.InfrastructureAssembler;
import com.drizzlepal.domains.taskcenter.domain.model.aggregate.TaskDefinition;
import com.drizzlepal.domains.taskcenter.domain.model.aggregate.TaskExecution;
import com.drizzlepal.domains.taskcenter.domain.model.aggregate.TaskLog;
import com.drizzlepal.domains.taskcenter.domain.model.enums.SchedulerProviderType;
import com.drizzlepal.domains.taskcenter.domain.model.enums.TaskExecutionStatus;
import com.drizzlepal.domains.taskcenter.domain.model.enums.TaskLogLevel;
import com.drizzlepal.domains.taskcenter.domain.model.enums.TaskTriggerSource;
import com.drizzlepal.domains.taskcenter.domain.model.enums.TaskType;
import com.drizzlepal.domains.taskcenter.domain.model.valueobject.TaskDefinitionId;
import com.drizzlepal.domains.taskcenter.domain.model.valueobject.TaskExecutionId;
import com.drizzlepal.domains.taskcenter.domain.model.valueobject.TaskLogId;
import com.drizzlepal.domains.taskcenter.infrastructure.persistence.dataobject.TaskDefinitionDO;
import com.drizzlepal.domains.taskcenter.infrastructure.persistence.dataobject.TaskExecutionDO;
import com.drizzlepal.domains.taskcenter.infrastructure.persistence.dataobject.TaskLogDO;

/** 任务中心装配器。 */
@Component
public class TaskCenterAssembler implements InfrastructureAssembler {

    public TaskDefinition toDomain(TaskDefinitionDO dataObject) {
        if (dataObject == null) {
            return null;
        }
        TaskDefinition definition = new TaskDefinition(new TaskDefinitionId(dataObject.getId()), dataObject.getCode(),
                dataObject.getName(), dataObject.getDescription(), TaskType.valueOf(dataObject.getTaskType()),
                dataObject.getCronExpression(), dataObject.getHandlerName(), dataObject.getParameterJson(),
                dataObject.getTimeoutSeconds(), dataObject.getMaxRetries(), dataObject.getRetryIntervalSeconds(),
                Boolean.TRUE.equals(dataObject.getEnabled()),
                dataObject.getProviderType() == null
                        ? SchedulerProviderType.LOCAL
                        : SchedulerProviderType.valueOf(dataObject.getProviderType()));
        definition.setProviderTaskId(dataObject.getProviderTaskId());
        definition.setCreatedBy(dataObject.getCreatedBy());
        definition.setUpdatedBy(dataObject.getUpdatedBy());
        definition.setDeleted(Boolean.TRUE.equals(dataObject.getDeleted()));
        definition.setDeletedBy(dataObject.getDeletedBy());
        definition.setCreatedAt(dataObject.getCreatedAt());
        definition.setUpdatedAt(dataObject.getUpdatedAt());
        definition.setDeletedAt(dataObject.getDeletedAt());
        return definition;
    }

    public TaskDefinitionDO toDataObject(TaskDefinition definition) {
        TaskDefinitionDO dataObject = new TaskDefinitionDO();
        dataObject.setId(definition.getId().getValue());
        dataObject.setCode(definition.getCode());
        dataObject.setName(definition.getName());
        dataObject.setDescription(definition.getDescription());
        dataObject.setTaskType(definition.getTaskType().name());
        dataObject.setCronExpression(definition.getCronExpression());
        dataObject.setHandlerName(definition.getHandlerName());
        dataObject.setParameterJson(definition.getParameterJson());
        dataObject.setTimeoutSeconds(definition.getTimeoutSeconds());
        dataObject.setMaxRetries(definition.getMaxRetries());
        dataObject.setRetryIntervalSeconds(definition.getRetryIntervalSeconds());
        dataObject.setEnabled(definition.isEnabled());
        dataObject.setProviderType(definition.getProviderType().name());
        dataObject.setProviderTaskId(definition.getProviderTaskId());
        return dataObject;
    }

    public TaskExecution toDomain(TaskExecutionDO dataObject) {
        if (dataObject == null) {
            return null;
        }
        TaskExecution execution = new TaskExecution(new TaskExecutionId(dataObject.getId()),
                new TaskDefinitionId(dataObject.getTaskDefinitionId()), dataObject.getTaskDefinitionCode(),
                dataObject.getTriggerSource() == null
                        ? TaskTriggerSource.MANUAL
                        : TaskTriggerSource.valueOf(dataObject.getTriggerSource()),
                dataObject.getRequestJson());
        execution.setCreatedBy(dataObject.getCreatedBy());
        execution.setUpdatedBy(dataObject.getUpdatedBy());
        execution.setDeleted(Boolean.TRUE.equals(dataObject.getDeleted()));
        execution.setDeletedBy(dataObject.getDeletedBy());
        execution.setCreatedAt(dataObject.getCreatedAt());
        execution.setUpdatedAt(dataObject.getUpdatedAt());
        execution.setDeletedAt(dataObject.getDeletedAt());
        execution
                .setStatus(dataObject.getStatus() == null ? null : TaskExecutionStatus.valueOf(dataObject.getStatus()));
        execution.setTriggerSource(dataObject.getTriggerSource() == null
                ? null
                : TaskTriggerSource.valueOf(dataObject.getTriggerSource()));
        execution.setRequestJson(dataObject.getRequestJson());
        execution.setResultJson(dataObject.getResultJson());
        execution.setErrorMessage(dataObject.getErrorMessage());
        execution.setProviderExecutionId(dataObject.getProviderExecutionId());
        execution.setStartAt(dataObject.getStartAt());
        execution.setEndAt(dataObject.getEndAt());
        execution.setDurationMillis(dataObject.getDurationMillis());
        execution.setRetryCount(dataObject.getRetryCount());
        return execution;
    }

    public TaskExecutionDO toDataObject(TaskExecution execution) {
        TaskExecutionDO dataObject = new TaskExecutionDO();
        dataObject.setId(execution.getId().getValue());
        dataObject.setTaskDefinitionId(execution.getTaskDefinitionId().getValue());
        dataObject.setTaskDefinitionCode(execution.getTaskDefinitionCode());
        dataObject.setTriggerSource(execution.getTriggerSource().name());
        dataObject.setStatus(execution.getStatus().name());
        dataObject.setRequestJson(execution.getRequestJson());
        dataObject.setResultJson(execution.getResultJson());
        dataObject.setErrorMessage(execution.getErrorMessage());
        dataObject.setProviderExecutionId(execution.getProviderExecutionId());
        dataObject.setStartAt(execution.getStartAt());
        dataObject.setEndAt(execution.getEndAt());
        dataObject.setDurationMillis(execution.getDurationMillis());
        dataObject.setRetryCount(execution.getRetryCount());
        return dataObject;
    }

    public TaskLog toDomain(TaskLogDO dataObject) {
        if (dataObject == null) {
            return null;
        }
        TaskLog taskLog = new TaskLog(new TaskLogId(dataObject.getId()),
                new TaskExecutionId(dataObject.getTaskExecutionId()),
                dataObject.getLevel() == null ? TaskLogLevel.INFO : TaskLogLevel.valueOf(dataObject.getLevel()),
                dataObject.getMessage());
        taskLog.setCreatedAt(dataObject.getCreatedAt());
        return taskLog;
    }

    public TaskLogDO toDataObject(TaskLog taskLog) {
        TaskLogDO dataObject = new TaskLogDO();
        dataObject.setId(taskLog.getId().getValue());
        dataObject.setTaskExecutionId(taskLog.getTaskExecutionId().getValue());
        dataObject.setLevel(taskLog.getLevel().name());
        dataObject.setMessage(taskLog.getMessage());
        dataObject.setCreatedAt(taskLog.getCreatedAt());
        return dataObject;
    }

}
