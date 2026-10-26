package com.drizzlepal.domains.workflow.api.service;

import java.util.Map;

import com.drizzlepal.domains.common.api.service.ApiService;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;
import com.drizzlepal.domains.workflow.application.command.CreateWorkflowDefinitionCommand;
import com.drizzlepal.domains.workflow.application.command.UpdateWorkflowDefinitionCommand;
import com.drizzlepal.domains.workflow.application.result.WorkflowDefinitionResult;
import com.drizzlepal.domains.workflow.domain.model.enums.WorkflowDefinitionStatus;

/** 工作流 Dubbo 门面。 */
public interface WorkflowApiService extends ApiService {

    WorkflowDefinitionResult createWorkflowDefinition(CreateWorkflowDefinitionCommand command, String operatorId);

    WorkflowDefinitionResult updateWorkflowDefinition(UpdateWorkflowDefinitionCommand command, String operatorId);

    WorkflowDefinitionResult findWorkflowDefinitionById(String id);

    PageResult<WorkflowDefinitionResult> pageWorkflowDefinitions(Pageable pageable, String keyword,
            WorkflowDefinitionStatus status);

    void deleteWorkflowDefinition(String id, String operatorId);

    WorkflowDefinitionResult publishWorkflowDefinition(String id, String operatorId);

    WorkflowDefinitionResult disableWorkflowDefinition(String id, String operatorId);

    String runWorkflowDefinition(String id, String operatorId, Map<String, Object> input);

}