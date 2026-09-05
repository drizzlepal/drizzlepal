package com.drizzlepal.domains.taskcenter.api.service;

import com.drizzlepal.domains.common.api.service.ApiService;
import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.common.domain.structure.Pageable;
import com.drizzlepal.domains.taskcenter.application.command.CreateTaskDefinitionCommand;
import com.drizzlepal.domains.taskcenter.application.command.TriggerTaskExecutionCommand;
import com.drizzlepal.domains.taskcenter.application.command.UpdateTaskDefinitionCommand;
import com.drizzlepal.domains.taskcenter.application.result.TaskDefinitionResult;
import com.drizzlepal.domains.taskcenter.application.result.TaskExecutionResult;
import com.drizzlepal.domains.taskcenter.application.result.TaskLogResult;

/** 任务中心 Dubbo 门面。 */
public interface TaskCenterApiService extends ApiService {

    TaskDefinitionResult createTaskDefinition(CreateTaskDefinitionCommand command, String operatorId);

    TaskDefinitionResult updateTaskDefinition(UpdateTaskDefinitionCommand command, String operatorId);

    TaskDefinitionResult findTaskDefinitionById(String id);

    PageResult<TaskDefinitionResult> pageTaskDefinitions(Pageable pageable, String keyword, String operatorId);

    void deleteTaskDefinition(String id, String operatorId);

    TaskExecutionResult triggerTask(TriggerTaskExecutionCommand command, String operatorId);

    TaskExecutionResult findTaskExecutionById(String id);

    PageResult<TaskExecutionResult> pageTaskExecutions(Pageable pageable, String taskDefinitionCode, String status);

    java.util.List<TaskLogResult> findTaskLogs(String executionId);

}
