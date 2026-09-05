package com.drizzlepal.domains.taskcenter.domain.model.aggregate;

import com.drizzlepal.domains.common.domain.model.aggregate.AbstractAuditableAggregate;
import com.drizzlepal.domains.taskcenter.domain.model.enums.SchedulerProviderType;
import com.drizzlepal.domains.taskcenter.domain.model.enums.TaskType;
import com.drizzlepal.domains.taskcenter.domain.model.valueobject.TaskDefinitionId;

/** 任务模板聚合。 */
public class TaskDefinition extends AbstractAuditableAggregate {

    private final TaskDefinitionId id;

    private String code;

    private String name;

    private String description;

    private TaskType taskType;

    private String cronExpression;

    private String handlerName;

    private String parameterJson;

    private Integer timeoutSeconds;

    private Integer maxRetries;

    private Integer retryIntervalSeconds;

    private boolean enabled;

    private SchedulerProviderType providerType;

    private String providerTaskId;

    public TaskDefinition(TaskDefinitionId id, String code, String name, String description, TaskType taskType,
            String cronExpression, String handlerName, String parameterJson, Integer timeoutSeconds, Integer maxRetries,
            Integer retryIntervalSeconds, boolean enabled, SchedulerProviderType providerType) {
        this.id = id;
        this.code = requireText(code, "任务编码不能为空");
        this.name = requireText(name, "任务名称不能为空");
        this.description = description;
        this.taskType = taskType == null ? TaskType.MANUAL : taskType;
        this.cronExpression = cronExpression;
        this.handlerName = requireText(handlerName, "任务处理器名称不能为空");
        this.parameterJson = parameterJson;
        this.timeoutSeconds = normalizePositive(timeoutSeconds, 3600);
        this.maxRetries = normalizeNonNegative(maxRetries, 0);
        this.retryIntervalSeconds = normalizeNonNegative(retryIntervalSeconds, 0);
        this.enabled = enabled;
        this.providerType = providerType == null ? SchedulerProviderType.LOCAL : providerType;
        validateSchedule();
    }

    public TaskDefinitionId getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = requireText(code, "任务编码不能为空");
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = requireText(name, "任务名称不能为空");
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public TaskType getTaskType() {
        return taskType;
    }

    public void setTaskType(TaskType taskType) {
        this.taskType = taskType == null ? TaskType.MANUAL : taskType;
        validateSchedule();
    }

    public String getCronExpression() {
        return cronExpression;
    }

    public void setCronExpression(String cronExpression) {
        this.cronExpression = cronExpression;
        validateSchedule();
    }

    public String getHandlerName() {
        return handlerName;
    }

    public void setHandlerName(String handlerName) {
        this.handlerName = requireText(handlerName, "任务处理器名称不能为空");
    }

    public String getParameterJson() {
        return parameterJson;
    }

    public void setParameterJson(String parameterJson) {
        this.parameterJson = parameterJson;
    }

    public Integer getTimeoutSeconds() {
        return timeoutSeconds;
    }

    public void setTimeoutSeconds(Integer timeoutSeconds) {
        this.timeoutSeconds = normalizePositive(timeoutSeconds, 3600);
    }

    public Integer getMaxRetries() {
        return maxRetries;
    }

    public void setMaxRetries(Integer maxRetries) {
        this.maxRetries = normalizeNonNegative(maxRetries, 0);
    }

    public Integer getRetryIntervalSeconds() {
        return retryIntervalSeconds;
    }

    public void setRetryIntervalSeconds(Integer retryIntervalSeconds) {
        this.retryIntervalSeconds = normalizeNonNegative(retryIntervalSeconds, 0);
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public SchedulerProviderType getProviderType() {
        return providerType;
    }

    public void setProviderType(SchedulerProviderType providerType) {
        this.providerType = providerType == null ? SchedulerProviderType.LOCAL : providerType;
    }

    public String getProviderTaskId() {
        return providerTaskId;
    }

    public void setProviderTaskId(String providerTaskId) {
        this.providerTaskId = providerTaskId;
    }

    private void validateSchedule() {
        if (taskType == TaskType.CRON && (cronExpression == null || cronExpression.isBlank())) {
            throw new IllegalArgumentException("CRON 任务必须配置表达式");
        }
    }

    private String requireText(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(message);
        }
        return value;
    }

    private Integer normalizePositive(Integer value, int defaultValue) {
        if (value == null || value <= 0) {
            return defaultValue;
        }
        return value;
    }

    private Integer normalizeNonNegative(Integer value, int defaultValue) {
        if (value == null || value < 0) {
            return defaultValue;
        }
        return value;
    }

}
