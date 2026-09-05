package com.drizzlepal.domains.taskcenter.domain.model.aggregate;

import java.time.LocalDateTime;

import com.drizzlepal.domains.common.domain.model.aggregate.AbstractAuditableAggregate;
import com.drizzlepal.domains.taskcenter.domain.model.enums.TaskExecutionStatus;
import com.drizzlepal.domains.taskcenter.domain.model.enums.TaskTriggerSource;
import com.drizzlepal.domains.taskcenter.domain.model.valueobject.TaskDefinitionId;
import com.drizzlepal.domains.taskcenter.domain.model.valueobject.TaskExecutionId;

/** 任务执行实例聚合。 */
public class TaskExecution extends AbstractAuditableAggregate {

    private final TaskExecutionId id;

    private final TaskDefinitionId taskDefinitionId;

    private final String taskDefinitionCode;

    private TaskTriggerSource triggerSource;

    private TaskExecutionStatus status;

    private String requestJson;

    private String resultJson;

    private String errorMessage;

    private String providerExecutionId;

    private LocalDateTime startAt;

    private LocalDateTime endAt;

    private Long durationMillis;

    private Integer retryCount;

    public TaskExecution(TaskExecutionId id, TaskDefinitionId taskDefinitionId, String taskDefinitionCode,
            TaskTriggerSource triggerSource, String requestJson) {
        this.id = id;
        this.taskDefinitionId = taskDefinitionId;
        this.taskDefinitionCode = taskDefinitionCode;
        this.triggerSource = triggerSource == null ? TaskTriggerSource.MANUAL : triggerSource;
        this.requestJson = requestJson;
        this.status = TaskExecutionStatus.PENDING;
        this.retryCount = 0;
    }

    public TaskExecutionId getId() {
        return id;
    }

    public TaskDefinitionId getTaskDefinitionId() {
        return taskDefinitionId;
    }

    public String getTaskDefinitionCode() {
        return taskDefinitionCode;
    }

    public TaskTriggerSource getTriggerSource() {
        return triggerSource;
    }

    public void setTriggerSource(TaskTriggerSource triggerSource) {
        this.triggerSource = triggerSource == null ? TaskTriggerSource.MANUAL : triggerSource;
    }

    public TaskExecutionStatus getStatus() {
        return status;
    }

    public void setStatus(TaskExecutionStatus status) {
        this.status = status == null ? TaskExecutionStatus.PENDING : status;
    }

    public void markRunning(String providerExecutionId) {
        this.status = TaskExecutionStatus.RUNNING;
        this.startAt = LocalDateTime.now();
        this.providerExecutionId = providerExecutionId;
    }

    public void markSuccess(String resultJson) {
        this.status = TaskExecutionStatus.SUCCESS;
        this.resultJson = resultJson;
        this.endAt = LocalDateTime.now();
        this.durationMillis = startAt == null ? null : java.time.Duration.between(startAt, endAt).toMillis();
    }

    public void markFailed(String errorMessage) {
        this.status = TaskExecutionStatus.FAILED;
        this.errorMessage = errorMessage;
        this.endAt = LocalDateTime.now();
        this.durationMillis = startAt == null ? null : java.time.Duration.between(startAt, endAt).toMillis();
    }

    public void markCanceled(String resultJson) {
        this.status = TaskExecutionStatus.CANCELED;
        this.resultJson = resultJson;
        this.endAt = LocalDateTime.now();
        this.durationMillis = startAt == null ? null : java.time.Duration.between(startAt, endAt).toMillis();
    }

    public void markTimeout(String errorMessage) {
        this.status = TaskExecutionStatus.TIMEOUT;
        this.errorMessage = errorMessage;
        this.endAt = LocalDateTime.now();
        this.durationMillis = startAt == null ? null : java.time.Duration.between(startAt, endAt).toMillis();
    }

    public String getRequestJson() {
        return requestJson;
    }

    public void setRequestJson(String requestJson) {
        this.requestJson = requestJson;
    }

    public String getResultJson() {
        return resultJson;
    }

    public void setResultJson(String resultJson) {
        this.resultJson = resultJson;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    public String getProviderExecutionId() {
        return providerExecutionId;
    }

    public void setProviderExecutionId(String providerExecutionId) {
        this.providerExecutionId = providerExecutionId;
    }

    public LocalDateTime getStartAt() {
        return startAt;
    }

    public void setStartAt(LocalDateTime startAt) {
        this.startAt = startAt;
    }

    public LocalDateTime getEndAt() {
        return endAt;
    }

    public void setEndAt(LocalDateTime endAt) {
        this.endAt = endAt;
    }

    public Long getDurationMillis() {
        return durationMillis;
    }

    public void setDurationMillis(Long durationMillis) {
        this.durationMillis = durationMillis;
    }

    public Integer getRetryCount() {
        return retryCount;
    }

    public void setRetryCount(Integer retryCount) {
        this.retryCount = retryCount;
    }

}
