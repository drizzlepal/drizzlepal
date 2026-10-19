package com.drizzlepal.domains.workflow.infrastructure.controller;

import java.util.List;
import java.util.Map;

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

import com.drizzlepal.domains.audit.api.annotation.AuditLog;
import com.drizzlepal.commons.logging.LogUtils;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.common.application.exception.AccessDeniedException;
import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.common.domain.structure.Pageable;
import com.drizzlepal.domains.common.infrastructure.controller.AbstractInfrastructureController;
import com.drizzlepal.domains.workflow.application.WorkflowDefinitionAdminService;
import com.drizzlepal.domains.workflow.application.service.WorkflowExecutionService;
import com.drizzlepal.domains.workflow.application.command.ApproveWorkflowNodeCommand;
import com.drizzlepal.domains.workflow.application.command.CancelWorkflowInstanceCommand;
import com.drizzlepal.domains.workflow.application.command.RunWorkflowDefinitionCommand;
import com.drizzlepal.domains.workflow.application.command.WorkflowInstancePageQuery;
import com.drizzlepal.domains.workflow.application.result.RunWorkflowResult;
import com.drizzlepal.domains.workflow.application.result.WorkflowInstanceResult;
import com.drizzlepal.domains.workflow.application.command.CreateWorkflowDefinitionCommand;
import com.drizzlepal.domains.workflow.application.command.UpdateWorkflowDefinitionCommand;
import com.drizzlepal.domains.workflow.application.result.WorkflowDefinitionResult;
import com.drizzlepal.domains.workflow.domain.model.enums.WorkflowDefinitionStatus;
import com.drizzlepal.domains.workflow.domain.model.enums.WorkflowInstanceStatus;
import com.drizzlepal.domains.workflow.domain.model.enums.WorkflowTriggerSource;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

/** 工作流 REST 控制器。 */
@Tag(name = "工作流")
@RestController
@RequestMapping("/api/workflow")
public class WorkflowController extends AbstractInfrastructureController {

    private final WorkflowDefinitionAdminService workflowDefinitionAdminService;

    private final WorkflowExecutionService workflowExecutionService;

    private final TokenContextProvider tokenContextProvider;

    /**
     * 构造工作流控制器。
     *
     * @param workflowDefinitionAdminService
     *        流程定义管理服务
     * @param workflowExecutionService
     *        工作流执行服务
     * @param tokenContextProvider
     *        令牌上下文提供者
     */
    public WorkflowController(WorkflowDefinitionAdminService workflowDefinitionAdminService,
            WorkflowExecutionService workflowExecutionService, TokenContextProvider tokenContextProvider) {
        this.workflowDefinitionAdminService = workflowDefinitionAdminService;
        this.workflowExecutionService = workflowExecutionService;
        this.tokenContextProvider = tokenContextProvider;
    }

    @Operation(summary = "创建流程定义")
    @AuditLog(module = "workflow", action = "create", targetType = "definition")
    @PostMapping("/definitions")
    public ResponseEntity<WorkflowDefinitionResult> createDefinition(
            @RequestBody CreateWorkflowDefinitionCommand command) {
        LogUtils.interfaceLog("接口调用 POST /api/workflow/definitions create code={}", command.getCode());
        return ResponseEntity.ok(workflowDefinitionAdminService.create(command, currentUserId()));
    }

    /**
     * 更新流程定义。
     *
     * @param id
     *        流程定义标识
     * @param command
     *        更新命令
     * @return 更新后的流程定义
     */
    @Operation(summary = "更新流程定义")
    @AuditLog(module = "workflow", action = "update", targetType = "definition")
    @PutMapping("/definitions/{id}")
    public ResponseEntity<WorkflowDefinitionResult> updateDefinition(@PathVariable String id,
            @RequestBody UpdateWorkflowDefinitionCommand command) {
        LogUtils.interfaceLog("接口调用 PUT /api/workflow/definitions/{id} update id={}", id);
        UpdateWorkflowDefinitionCommand updateCommand = new UpdateWorkflowDefinitionCommand(id, command.getCode(),
                command.getName(), command.getDescription(), command.getGraph());
        return ResponseEntity.ok(workflowDefinitionAdminService.update(updateCommand, currentUserId()));
    }

    @Operation(summary = "流程定义详情")
    @GetMapping("/definitions/{id}")
    public ResponseEntity<WorkflowDefinitionResult> findDefinition(@PathVariable String id) {
        return ResponseEntity.ok(workflowDefinitionAdminService.findById(id));
    }

    @Operation(summary = "流程定义分页")
    @GetMapping("/definitions")
    public ResponseEntity<PageResult<WorkflowDefinitionResult>> pageDefinitions(
            @RequestParam(defaultValue = "1") int page, @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) WorkflowDefinitionStatus status) {
        return ResponseEntity.ok(workflowDefinitionAdminService.page(new Pageable(page, size), keyword, status));
    }

    @Operation(summary = "删除流程定义")
    @AuditLog(module = "workflow", action = "delete", targetType = "definition")
    @DeleteMapping("/definitions/{id}")
    public ResponseEntity<Void> deleteDefinition(@PathVariable String id) {
        workflowDefinitionAdminService.delete(id, currentUserId());
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "发布流程定义")
    @AuditLog(module = "workflow", action = "publish", targetType = "definition")
    @PostMapping("/definitions/{id}/publish")
    public ResponseEntity<WorkflowDefinitionResult> publishDefinition(@PathVariable String id) {
        return ResponseEntity.ok(workflowDefinitionAdminService.publish(id, currentUserId()));
    }

    @Operation(summary = "停用流程定义")
    @AuditLog(module = "workflow", action = "disable", targetType = "definition")
    @PostMapping("/definitions/{id}/disable")
    public ResponseEntity<WorkflowDefinitionResult> disableDefinition(@PathVariable String id) {
        return ResponseEntity.ok(workflowDefinitionAdminService.disable(id, currentUserId()));
    }

    @Operation(summary = "流程定义状态列表")
    @GetMapping("/definition-statuses")
    public ResponseEntity<List<WorkflowDefinitionStatus>> definitionStatuses() {
        return ResponseEntity.ok(List.of(WorkflowDefinitionStatus.values()));
    }

    /**
     * 触发流程运行。
     *
     * @param id
     *        流程定义标识
     * @return 流程运行结果
     */
    @Operation(summary = "触发流程运行")
    @AuditLog(module = "workflow", action = "run", targetType = "instance")
    @PostMapping("/definitions/{id}/run")
    public ResponseEntity<RunWorkflowResult> runDefinition(@PathVariable String id,
            @RequestBody(required = false) Map<String, Object> input) {
        RunWorkflowResult result = workflowExecutionService
                .run(new RunWorkflowDefinitionCommand(id, WorkflowTriggerSource.MANUAL, currentUserId(), input));
        LogUtils.interfaceLog("接口调用 POST /api/workflow/definitions/{id}/run id={} instance={}", id,
                result.getInstanceId());
        return ResponseEntity.ok(result);
    }

    /**
     * 工作流实例分页。
     *
     * @param page
     *        页码
     * @param size
     *        每页数量
     * @param code
     *        流程编码
     * @param operatorId
     *        操作人标识
     * @param status
     *        实例状态
     * @return 实例分页结果
     */
    @Operation(summary = "工作流实例分页")
    @GetMapping("/instances")
    public ResponseEntity<PageResult<WorkflowInstanceResult>> pageInstances(@RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int size, @RequestParam(required = false) String code,
            @RequestParam(required = false) String operatorId,
            @RequestParam(required = false) WorkflowInstanceStatus status) {
        WorkflowInstancePageQuery query = new WorkflowInstancePageQuery();
        query.setCode(code);
        query.setOperatorId(operatorId);
        query.setStatus(status);
        return ResponseEntity.ok(workflowExecutionService.pageInstances(query));
    }

    @Operation(summary = "工作流实例详情")
    @GetMapping("/instances/{id}")
    public ResponseEntity<WorkflowInstanceResult> findInstance(@PathVariable String id) {
        return ResponseEntity.ok(workflowExecutionService.getInstance(id));
    }

    @Operation(summary = "审批工作流节点")
    @AuditLog(module = "workflow", action = "approve", targetType = "instance")
    @PostMapping("/instances/{id}/nodes/{nodeKey}/approve")
    public ResponseEntity<WorkflowInstanceResult> approveNode(@PathVariable String id, @PathVariable String nodeKey,
            @RequestParam(defaultValue = "true") boolean approve, @RequestParam(required = false) String comment,
            @RequestBody(required = false) Map<String, Object> output) {
        return ResponseEntity.ok(workflowExecutionService
                .approve(new ApproveWorkflowNodeCommand(id, nodeKey, approve, comment, output, currentUserId())));
    }

    @Operation(summary = "取消工作流实例")
    @AuditLog(module = "workflow", action = "cancel", targetType = "instance")
    @PostMapping("/instances/{id}/cancel")
    public ResponseEntity<WorkflowInstanceResult> cancelInstance(@PathVariable String id) {
        return ResponseEntity
                .ok(workflowExecutionService.cancel(new CancelWorkflowInstanceCommand(id, currentUserId())));
    }

    @Operation(summary = "恢复工作流实例（Checkpoint 续跑）")
    @AuditLog(module = "workflow", action = "resume", targetType = "instance")
    @PostMapping("/instances/{id}/resume")
    public ResponseEntity<WorkflowInstanceResult> resumeInstance(@PathVariable String id) {
        return ResponseEntity.ok(workflowExecutionService.resume(id));
    }

    private String currentUserId() {
        return tokenContextProvider.getUserId().orElseThrow(() -> new AccessDeniedException("当前用户不存在或访问令牌无效"));
    }

}