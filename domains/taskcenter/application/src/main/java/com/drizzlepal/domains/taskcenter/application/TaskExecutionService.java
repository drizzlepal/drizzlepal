package com.drizzlepal.domains.taskcenter.application;

import java.util.List;

import com.drizzlepal.domains.common.application.service.ApplicationService;
import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.common.domain.structure.Pageable;
import com.drizzlepal.domains.taskcenter.application.command.TriggerTaskExecutionCommand;
import com.drizzlepal.domains.taskcenter.application.result.TaskExecutionResult;
import com.drizzlepal.domains.taskcenter.application.result.TaskLogResult;

/** 任务执行服务。 */
public interface TaskExecutionService extends ApplicationService {

    TaskExecutionResult trigger(TriggerTaskExecutionCommand command, String operatorId);

    TaskExecutionResult run(String taskDefinitionCode, String requestJson, String triggerSource, String operatorId);

    TaskExecutionResult findById(String id);

    PageResult<TaskExecutionResult> page(Pageable pageable, String taskDefinitionCode, String status);

    List<TaskLogResult> findLogsByExecutionId(String taskExecutionId);

    void cancel(String executionId, String operatorId);

}
