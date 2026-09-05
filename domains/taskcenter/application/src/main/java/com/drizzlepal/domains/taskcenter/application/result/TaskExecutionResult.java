package com.drizzlepal.domains.taskcenter.application.result;

import java.time.LocalDateTime;

import com.drizzlepal.domains.common.application.result.AbstractApplicationResult;
import com.drizzlepal.domains.taskcenter.domain.model.enums.TaskExecutionStatus;
import com.drizzlepal.domains.taskcenter.domain.model.enums.TaskTriggerSource;

/** 任务执行结果。 */
public class TaskExecutionResult extends AbstractApplicationResult {

    private final String id;
    private final String taskDefinitionId;
    private final String taskDefinitionCode;
    private final TaskTriggerSource triggerSource;
    private final TaskExecutionStatus status;
    private final String requestJson;
    private final String resultJson;
    private final String errorMessage;
    private final String providerExecutionId;
    private final LocalDateTime startAt;
    private final LocalDateTime endAt;
    private final Long durationMillis;
    private final Integer retryCount;

    public TaskExecutionResult(String id, String taskDefinitionId, String taskDefinitionCode,
            TaskTriggerSource triggerSource, TaskExecutionStatus status, String requestJson, String resultJson,
            String errorMessage, String providerExecutionId, LocalDateTime startAt, LocalDateTime endAt,
            Long durationMillis, Integer retryCount) {
        this.id = id;
        this.taskDefinitionId = taskDefinitionId;
        this.taskDefinitionCode = taskDefinitionCode;
        this.triggerSource = triggerSource;
        this.status = status;
        this.requestJson = requestJson;
        this.resultJson = resultJson;
        this.errorMessage = errorMessage;
        this.providerExecutionId = providerExecutionId;
        this.startAt = startAt;
        this.endAt = endAt;
        this.durationMillis = durationMillis;
        this.retryCount = retryCount;
    }

    public String getId() {
        return id;
    }

    public String getTaskDefinitionId() {
        return taskDefinitionId;
    }

    public String getTaskDefinitionCode() {
        return taskDefinitionCode;
    }

    public TaskTriggerSource getTriggerSource() {
        return triggerSource;
    }

    public TaskExecutionStatus getStatus() {
        return status;
    }

    public String getRequestJson() {
        return requestJson;
    }

    public String getResultJson() {
        return resultJson;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public String getProviderExecutionId() {
        return providerExecutionId;
    }

    public LocalDateTime getStartAt() {
        return startAt;
    }

    public LocalDateTime getEndAt() {
        return endAt;
    }

    public Long getDurationMillis() {
        return durationMillis;
    }

    public Integer getRetryCount() {
        return retryCount;
    }

}
