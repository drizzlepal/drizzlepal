package com.drizzlepal.domains.taskcenter.domain.port;

import java.util.Set;

import com.drizzlepal.domains.taskcenter.domain.model.aggregate.TaskDefinition;
import com.drizzlepal.domains.taskcenter.domain.model.aggregate.TaskExecution;
import com.drizzlepal.domains.taskcenter.domain.model.enums.SchedulerProviderType;
import com.drizzlepal.domains.taskcenter.domain.model.enums.TaskType;

/** 调度器实现端口。 */
public interface SchedulerProvider {

    SchedulerProviderType getProviderType();

    Set<TaskType> supportedTaskTypes();

    String register(TaskDefinition taskDefinition);

    String update(TaskDefinition taskDefinition);

    void unregister(TaskDefinition taskDefinition);

    String trigger(TaskDefinition taskDefinition, String requestJson);

    void cancel(TaskExecution taskExecution);

}
