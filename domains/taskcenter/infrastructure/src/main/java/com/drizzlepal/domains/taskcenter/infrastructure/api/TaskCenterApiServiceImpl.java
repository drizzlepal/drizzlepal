package com.drizzlepal.domains.taskcenter.infrastructure.api;

import java.util.List;

import org.apache.dubbo.config.annotation.DubboService;
import org.springframework.stereotype.Component;

import com.drizzlepal.domains.common.api.service.AbstractApiService;
import com.drizzlepal.domains.taskcenter.api.service.TaskCenterApiService;
import com.drizzlepal.domains.taskcenter.application.TaskDefinitionAdminService;
import com.drizzlepal.domains.taskcenter.application.TaskExecutionService;
import com.drizzlepal.domains.taskcenter.application.command.CreateTaskDefinitionCommand;
import com.drizzlepal.domains.taskcenter.application.command.TriggerTaskExecutionCommand;
import com.drizzlepal.domains.taskcenter.application.command.UpdateTaskDefinitionCommand;
import com.drizzlepal.domains.taskcenter.application.result.TaskDefinitionResult;
import com.drizzlepal.domains.taskcenter.application.result.TaskExecutionResult;
import com.drizzlepal.domains.taskcenter.application.result.TaskLogResult;
import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.common.domain.structure.Pageable;

/** 任务中心 Dubbo 实现。 */
@Component
@DubboService
public class TaskCenterApiServiceImpl extends AbstractApiService implements TaskCenterApiService {

    private final TaskDefinitionAdminService taskDefinitionAdminService;
    private final TaskExecutionService taskExecutionService;

    public TaskCenterApiServiceImpl(TaskDefinitionAdminService taskDefinitionAdminService,
            TaskExecutionService taskExecutionService) {
        this.taskDefinitionAdminService = taskDefinitionAdminService;
        this.taskExecutionService = taskExecutionService;
    }

    @Override
    public TaskDefinitionResult createTaskDefinition(CreateTaskDefinitionCommand command, String operatorId) {
        return taskDefinitionAdminService.create(command, operatorId);
    }

    @Override
    public TaskDefinitionResult updateTaskDefinition(UpdateTaskDefinitionCommand command, String operatorId) {
        return taskDefinitionAdminService.update(command, operatorId);
    }

    @Override
    public TaskDefinitionResult findTaskDefinitionById(String id) {
        return taskDefinitionAdminService.findById(id);
    }

    @Override
    public PageResult<TaskDefinitionResult> pageTaskDefinitions(Pageable pageable, String keyword, String operatorId) {
        return taskDefinitionAdminService.page(pageable, keyword, operatorId);
    }

    @Override
    public void deleteTaskDefinition(String id, String operatorId) {
        taskDefinitionAdminService.delete(id, operatorId);
    }

    @Override
    public TaskExecutionResult triggerTask(TriggerTaskExecutionCommand command, String operatorId) {
        return taskExecutionService.trigger(command, operatorId);
    }

    @Override
    public TaskExecutionResult findTaskExecutionById(String id) {
        return taskExecutionService.findById(id);
    }

    @Override
    public PageResult<TaskExecutionResult> pageTaskExecutions(Pageable pageable, String taskDefinitionCode,
            String status) {
        return taskExecutionService.page(pageable, taskDefinitionCode, status);
    }

    @Override
    public List<TaskLogResult> findTaskLogs(String executionId) {
        return taskExecutionService.findLogsByExecutionId(executionId);
    }

}
