package com.drizzlepal.domains.workflow.application;

import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;
import com.drizzlepal.domains.workflow.application.command.CreateWorkflowDefinitionCommand;
import com.drizzlepal.domains.workflow.application.command.UpdateWorkflowDefinitionCommand;
import com.drizzlepal.domains.workflow.application.result.WorkflowDefinitionResult;
import com.drizzlepal.domains.workflow.domain.model.enums.WorkflowDefinitionStatus;

/** 流程定义管理服务。 */
public interface WorkflowDefinitionAdminService {

    WorkflowDefinitionResult create(CreateWorkflowDefinitionCommand command, String operatorId);

    WorkflowDefinitionResult update(UpdateWorkflowDefinitionCommand command, String operatorId);

    WorkflowDefinitionResult findById(String id);

    PageResult<WorkflowDefinitionResult> page(Pageable pageable, String keyword, WorkflowDefinitionStatus status);

    void delete(String id, String operatorId);

    WorkflowDefinitionResult publish(String id, String operatorId);

    WorkflowDefinitionResult disable(String id, String operatorId);

}