package com.drizzlepal.domains.taskcenter.domain.model.valueobject;

import java.util.Set;

import com.drizzlepal.domains.taskcenter.domain.model.enums.SchedulerProviderType;
import com.drizzlepal.domains.taskcenter.domain.model.enums.TaskType;

/** 调度器提供方信息。 */
public class TaskProviderInfo {

    private final SchedulerProviderType providerType;

    private final Set<TaskType> supportedTaskTypes;

    public TaskProviderInfo(SchedulerProviderType providerType, Set<TaskType> supportedTaskTypes) {
        this.providerType = providerType;
        this.supportedTaskTypes = supportedTaskTypes;
    }

    public SchedulerProviderType getProviderType() {
        return providerType;
    }

    public Set<TaskType> getSupportedTaskTypes() {
        return supportedTaskTypes;
    }

}
