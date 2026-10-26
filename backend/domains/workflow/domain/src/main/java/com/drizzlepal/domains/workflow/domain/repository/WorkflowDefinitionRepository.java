package com.drizzlepal.domains.workflow.domain.repository;

import java.util.Optional;

import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;
import com.drizzlepal.domains.workflow.domain.model.aggregate.WorkflowDefinition;
import com.drizzlepal.domains.workflow.domain.model.enums.WorkflowDefinitionStatus;
import com.drizzlepal.domains.workflow.domain.model.valueobject.WorkflowDefinitionId;

/** 流程定义仓储。 */
public interface WorkflowDefinitionRepository extends DomainRepository {

    WorkflowDefinition save(WorkflowDefinition workflowDefinition);

    Optional<WorkflowDefinition> findById(WorkflowDefinitionId id);

    Optional<WorkflowDefinition> findByCode(String code);

    PageResult<WorkflowDefinition> page(Pageable pageable, String keyword, WorkflowDefinitionStatus status);

    boolean existsByCodeAndIdNot(String code, WorkflowDefinitionId id);

    void deleteById(WorkflowDefinitionId id);

}