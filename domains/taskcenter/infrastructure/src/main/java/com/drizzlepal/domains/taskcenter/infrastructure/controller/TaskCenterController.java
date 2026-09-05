package com.drizzlepal.domains.taskcenter.infrastructure.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.common.domain.structure.Pageable;
import com.drizzlepal.domains.common.infrastructure.controller.AbstractInfrastructureController;
import com.drizzlepal.domains.taskcenter.application.TaskDefinitionAdminService;
import com.drizzlepal.domains.taskcenter.application.TaskExecutionService;
import com.drizzlepal.domains.taskcenter.application.command.CreateTaskDefinitionCommand;
import com.drizzlepal.domains.taskcenter.application.command.TriggerTaskExecutionCommand;
import com.drizzlepal.domains.taskcenter.application.command.UpdateTaskDefinitionCommand;
import com.drizzlepal.domains.taskcenter.application.result.TaskDefinitionResult;
import com.drizzlepal.domains.taskcenter.application.result.TaskExecutionResult;
import com.drizzlepal.domains.taskcenter.application.result.TaskLogResult;
import com.drizzlepal.domains.taskcenter.domain.model.enums.SchedulerProviderType;
import com.drizzlepal.domains.taskcenter.domain.model.enums.TaskType;
import com.drizzlepal.domains.taskcenter.infrastructure.config.properties.TaskCenterProperties;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

/** 任务中心 REST 控制器。 */
@Tag(name = "任务中心")
@RestController
@RequestMapping("/api/admin/task-center")
public class TaskCenterController extends AbstractInfrastructureController {

    private final TaskDefinitionAdminService taskDefinitionAdminService;
    private final TaskExecutionService taskExecutionService;
    private final TokenContextProvider tokenContextProvider;
    private final TaskCenterProperties taskCenterProperties;

    public TaskCenterController(TaskDefinitionAdminService taskDefinitionAdminService,
            TaskExecutionService taskExecutionService, TokenContextProvider tokenContextProvider,
            TaskCenterProperties taskCenterProperties) {
        this.taskDefinitionAdminService = taskDefinitionAdminService;
        this.taskExecutionService = taskExecutionService;
        this.tokenContextProvider = tokenContextProvider;
        this.taskCenterProperties = taskCenterProperties;
    }

    @Operation(summary = "创建任务模板")
    @PostMapping("/definitions")
    public ResponseEntity<TaskDefinitionResult> createDefinition(@RequestBody CreateTaskDefinitionCommand command) {
        LogUtils.interfaceLog("接口调用 POST /api/admin/task-center/definitions create code={}", command.getCode());
        return ResponseEntity.ok(taskDefinitionAdminService.create(command, currentUserId()));
    }

    @Operation(summary = "更新任务模板")
    @PutMapping("/definitions/{id}")
    public ResponseEntity<TaskDefinitionResult> updateDefinition(@PathVariable String id,
            @RequestBody UpdateTaskDefinitionCommand command) {
        LogUtils.interfaceLog("接口调用 PUT /api/admin/task-center/definitions/{id} update id={}", id);
        UpdateTaskDefinitionCommand updateCommand = new UpdateTaskDefinitionCommand(id, command.getCode(),
                command.getName(), command.getDescription(), command.getTaskType(), command.getCronExpression(),
                command.getHandlerName(), command.getParameterJson(), command.getTimeoutSeconds(),
                command.getMaxRetries(), command.getRetryIntervalSeconds(), command.isEnabled(),
                command.getProviderType());
        return ResponseEntity.ok(taskDefinitionAdminService.update(updateCommand, currentUserId()));
    }

    @Operation(summary = "任务模板详情")
    @GetMapping("/definitions/{id}")
    public ResponseEntity<TaskDefinitionResult> findDefinition(@PathVariable String id) {
        return ResponseEntity.ok(taskDefinitionAdminService.findById(id));
    }

    @Operation(summary = "任务模板分页")
    @GetMapping("/definitions")
    public ResponseEntity<PageResult<TaskDefinitionResult>> pageDefinitions(@RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size, @RequestParam(required = false) String keyword) {
        return ResponseEntity.ok(taskDefinitionAdminService.page(new Pageable(page, size), keyword, currentUserId()));
    }

    @Operation(summary = "删除任务模板")
    @DeleteMapping("/definitions/{id}")
    public ResponseEntity<Void> deleteDefinition(@PathVariable String id) {
        taskDefinitionAdminService.delete(id, currentUserId());
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "触发任务执行")
    @PostMapping("/executions/trigger")
    public ResponseEntity<TaskExecutionResult> trigger(@RequestBody TriggerTaskExecutionCommand command) {
        return ResponseEntity.ok(taskExecutionService.trigger(command, currentUserId()));
    }

    @Operation(summary = "任务执行详情")
    @GetMapping("/executions/{id}")
    public ResponseEntity<TaskExecutionResult> findExecution(@PathVariable String id) {
        return ResponseEntity.ok(taskExecutionService.findById(id));
    }

    @Operation(summary = "任务执行分页")
    @GetMapping("/executions")
    public ResponseEntity<PageResult<TaskExecutionResult>> pageExecutions(@RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size, @RequestParam(required = false) String taskDefinitionCode,
            @RequestParam(required = false) String status) {
        return ResponseEntity.ok(taskExecutionService.page(new Pageable(page, size), taskDefinitionCode, status));
    }

    @Operation(summary = "任务日志")
    @GetMapping("/executions/{id}/logs")
    public ResponseEntity<List<TaskLogResult>> findLogs(@PathVariable String id) {
        return ResponseEntity.ok(taskExecutionService.findLogsByExecutionId(id));
    }

    @Operation(summary = "取消任务执行")
    @PostMapping("/executions/{id}/cancel")
    public ResponseEntity<Void> cancel(@PathVariable String id) {
        taskExecutionService.cancel(id, currentUserId());
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "支持的调度器类型")
    @GetMapping("/providers")
    public ResponseEntity<List<SchedulerProviderType>> providers() {
        return ResponseEntity.ok(List.of(SchedulerProviderType.values()));
    }

    @Operation(summary = "支持的任务类型")
    @GetMapping("/task-types")
    public ResponseEntity<List<TaskType>> taskTypes() {
        return ResponseEntity.ok(List.of(TaskType.values()));
    }

    private String currentUserId() {
        return tokenContextProvider.getUserId().orElseThrow(() -> new AccessDeniedException("当前用户不存在或访问令牌无效"));
    }

}
