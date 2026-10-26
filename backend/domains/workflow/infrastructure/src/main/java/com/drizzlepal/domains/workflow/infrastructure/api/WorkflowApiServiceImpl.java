package com.drizzlepal.domains.workflow.infrastructure.api;

import java.util.Map;

import org.apache.dubbo.config.annotation.DubboService;
import org.springframework.stereotype.Component;

import com.drizzlepal.domains.common.api.service.AbstractApiService;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;
import com.drizzlepal.domains.workflow.api.service.WorkflowApiService;
import com.drizzlepal.domains.workflow.application.WorkflowDefinitionAdminService;
import com.drizzlepal.domains.workflow.application.command.CreateWorkflowDefinitionCommand;
import com.drizzlepal.domains.workflow.application.command.RunWorkflowDefinitionCommand;
import com.drizzlepal.domains.workflow.application.command.UpdateWorkflowDefinitionCommand;
import com.drizzlepal.domains.workflow.application.result.WorkflowDefinitionResult;
import com.drizzlepal.domains.workflow.application.service.WorkflowExecutionService;
import com.drizzlepal.domains.workflow.domain.model.enums.WorkflowDefinitionStatus;
import com.drizzlepal.domains.workflow.domain.model.enums.WorkflowTriggerSource;

/** 工作流 Dubbo 实现。 */
@Component
@DubboService
public class WorkflowApiServiceImpl extends AbstractApiService implements WorkflowApiService {

    private final WorkflowDefinitionAdminService workflowDefinitionAdminService;

    private final WorkflowExecutionService workflowExecutionService;

    public WorkflowApiServiceImpl(WorkflowDefinitionAdminService workflowDefinitionAdminService,
            WorkflowExecutionService workflowExecutionService) {
        this.workflowDefinitionAdminService = workflowDefinitionAdminService;
        this.workflowExecutionService = workflowExecutionService;
    }

    @Override
    public WorkflowDefinitionResult createWorkflowDefinition(CreateWorkflowDefinitionCommand command,
            String operatorId) {
        return workflowDefinitionAdminService.create(command, operatorId);
    }

    @Override
    public WorkflowDefinitionResult updateWorkflowDefinition(UpdateWorkflowDefinitionCommand command,
            String operatorId) {
        return workflowDefinitionAdminService.update(command, operatorId);
    }

    @Override
    public WorkflowDefinitionResult findWorkflowDefinitionById(String id) {
        return workflowDefinitionAdminService.findById(id);
    }

    @Override
    public PageResult<WorkflowDefinitionResult> pageWorkflowDefinitions(Pageable pageable, String keyword,
            WorkflowDefinitionStatus status) {
        return workflowDefinitionAdminService.page(pageable, keyword, status);
    }

    @Override
    public void deleteWorkflowDefinition(String id, String operatorId) {
        workflowDefinitionAdminService.delete(id, operatorId);
    }

    @Override
    public WorkflowDefinitionResult publishWorkflowDefinition(String id, String operatorId) {
        return workflowDefinitionAdminService.publish(id, operatorId);
    }

    @Override
    public WorkflowDefinitionResult disableWorkflowDefinition(String id, String operatorId) {
        return workflowDefinitionAdminService.disable(id, operatorId);
    }

    @Override
    public String runWorkflowDefinition(String id, String operatorId, Map<String, Object> input) {
        return workflowExecutionService
                .run(new RunWorkflowDefinitionCommand(id, WorkflowTriggerSource.MANUAL, operatorId, input))
                .getInstanceId();
    }

}