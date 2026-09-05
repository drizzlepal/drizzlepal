package com.drizzlepal.domains.taskcenter.application.result;

import com.drizzlepal.domains.common.application.result.AbstractApplicationResult;
import com.drizzlepal.domains.taskcenter.domain.model.enums.SchedulerProviderType;
import com.drizzlepal.domains.taskcenter.domain.model.enums.TaskType;

/** 任务模板结果。 */
public class TaskDefinitionResult extends AbstractApplicationResult {

    private final String id;
    private final String code;
    private final String name;
    private final String description;
    private final TaskType taskType;
    private final String cronExpression;
    private final String handlerName;
    private final String parameterJson;
    private final Integer timeoutSeconds;
    private final Integer maxRetries;
    private final Integer retryIntervalSeconds;
    private final boolean enabled;
    private final SchedulerProviderType providerType;
    private final String providerTaskId;

    public TaskDefinitionResult(String id, String code, String name, String description, TaskType taskType,
            String cronExpression, String handlerName, String parameterJson, Integer timeoutSeconds, Integer maxRetries,
            Integer retryIntervalSeconds, boolean enabled, SchedulerProviderType providerType, String providerTaskId) {
        this.id = id;
        this.code = code;
        this.name = name;
        this.description = description;
        this.taskType = taskType;
        this.cronExpression = cronExpression;
        this.handlerName = handlerName;
        this.parameterJson = parameterJson;
        this.timeoutSeconds = timeoutSeconds;
        this.maxRetries = maxRetries;
        this.retryIntervalSeconds = retryIntervalSeconds;
        this.enabled = enabled;
        this.providerType = providerType;
        this.providerTaskId = providerTaskId;
    }

    public String getId() {
        return id;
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

    public TaskType getTaskType() {
        return taskType;
    }

    public String getCronExpression() {
        return cronExpression;
    }

    public String getHandlerName() {
        return handlerName;
    }

    public String getParameterJson() {
        return parameterJson;
    }

    public Integer getTimeoutSeconds() {
        return timeoutSeconds;
    }

    public Integer getMaxRetries() {
        return maxRetries;
    }

    public Integer getRetryIntervalSeconds() {
        return retryIntervalSeconds;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public SchedulerProviderType getProviderType() {
        return providerType;
    }

    public String getProviderTaskId() {
        return providerTaskId;
    }

}
