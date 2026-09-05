package com.drizzlepal.domains.taskcenter.application.port;

import com.drizzlepal.domains.taskcenter.domain.model.aggregate.TaskDefinition;
import com.drizzlepal.domains.taskcenter.domain.model.aggregate.TaskExecution;

/** 任务执行处理器。 */
public interface TaskHandler {

    String getName();

    void execute(TaskDefinition taskDefinition, TaskExecution taskExecution);

}
