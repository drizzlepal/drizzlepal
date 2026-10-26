package com.drizzlepal.domains.workflow.application;

import java.util.UUID;

import com.drizzlepal.domains.common.application.service.AbstractApplicationService;
import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.common.domain.repository.PageResult;
import com.drizzlepal.domains.common.domain.repository.Pageable;
import com.drizzlepal.domains.workflow.application.command.CreateWorkflowDefinitionCommand;
import com.drizzlepal.domains.workflow.application.command.UpdateWorkflowDefinitionCommand;
import com.drizzlepal.domains.workflow.application.result.WorkflowDefinitionResult;
import com.drizzlepal.domains.workflow.domain.exception.WorkflowDefinitionCodeDuplicateException;
import com.drizzlepal.domains.workflow.domain.exception.WorkflowDefinitionNotFoundException;
import com.drizzlepal.domains.workflow.domain.model.aggregate.WorkflowDefinition;
import com.drizzlepal.domains.workflow.domain.model.enums.WorkflowDefinitionStatus;
import com.drizzlepal.domains.workflow.domain.model.valueobject.WorkflowDefinitionId;
import com.drizzlepal.domains.workflow.domain.port.WorkflowGraphValidatorPort;
import com.drizzlepal.domains.workflow.domain.repository.WorkflowDefinitionRepository;

/** 流程定义管理实现。 */
public class WorkflowDefinitionAdminServiceImpl extends AbstractApplicationService
        implements WorkflowDefinitionAdminService {

    private final WorkflowDefinitionRepository workflowDefinitionRepository;

    private final WorkflowGraphValidatorPort validator;

    private final DomainLogger domainLogger;

    public WorkflowDefinitionAdminServiceImpl(WorkflowDefinitionRepository workflowDefinitionRepository,
            DomainLogger domainLogger, WorkflowGraphValidatorPort validator) {
        this.workflowDefinitionRepository = workflowDefinitionRepository;
        this.domainLogger = domainLogger;
        this.validator = validator;
    }

    @Override
    public WorkflowDefinitionResult create(CreateWorkflowDefinitionCommand command, String operatorId) {
        ensureCodeUnique(command.getCode(), null);
        WorkflowDefinition definition = new WorkflowDefinition(new WorkflowDefinitionId(UUID.randomUUID().toString()),
                command.getCode(), command.getName(), command.getDescription(), WorkflowDefinitionStatus.DRAFT,
                command.getGraph());
        definition.setCreatedBy(operatorId);
        definition.setUpdatedBy(operatorId);
        definition = workflowDefinitionRepository.save(definition);
        domainLogger.operation("创建流程定义 code={} name={} nodes={}", definition.getCode(), definition.getName(),
                definition.getGraph().getNodes().size());
        return toResult(definition);
    }

    @Override
    public WorkflowDefinitionResult update(UpdateWorkflowDefinitionCommand command, String operatorId) {
        WorkflowDefinition definition = workflowDefinitionRepository.findById(new WorkflowDefinitionId(command.getId()))
                .orElseThrow(() -> new WorkflowDefinitionNotFoundException(command.getId()));
        ensureCodeUnique(command.getCode(), definition.getId());
        definition.setCode(command.getCode());
        definition.setName(command.getName());
        definition.setDescription(command.getDescription());
        definition.setGraph(command.getGraph());
        definition.setUpdatedBy(operatorId);
        definition = workflowDefinitionRepository.save(definition);
        domainLogger.operation("更新流程定义 id={} code={}", definition.getId().getValue(), definition.getCode());
        return toResult(definition);
    }

    @Override
    public WorkflowDefinitionResult findById(String id) {
        return toResult(workflowDefinitionRepository.findById(new WorkflowDefinitionId(id))
                .orElseThrow(() -> new WorkflowDefinitionNotFoundException(id)));
    }

    @Override
    public PageResult<WorkflowDefinitionResult> page(Pageable pageable, String keyword,
            WorkflowDefinitionStatus status) {
        PageResult<WorkflowDefinition> result = workflowDefinitionRepository.page(pageable, keyword, status);
        return new PageResult<>(result.getRecords().stream().map(this::toResult).toList(), result.getTotal(),
                result.getPage(), result.getSize());
    }

    @Override
    public void delete(String id, String operatorId) {
        WorkflowDefinition definition = workflowDefinitionRepository.findById(new WorkflowDefinitionId(id))
                .orElseThrow(() -> new WorkflowDefinitionNotFoundException(id));
        workflowDefinitionRepository.deleteById(definition.getId());
        domainLogger.operation("删除流程定义 id={} code={}", id, definition.getCode());
    }

    @Override
    public WorkflowDefinitionResult publish(String id, String operatorId) {
        WorkflowDefinition definition = workflowDefinitionRepository.findById(new WorkflowDefinitionId(id))
                .orElseThrow(() -> new WorkflowDefinitionNotFoundException(id));
        definition.publish(validator);
        definition.setUpdatedBy(operatorId);
        definition = workflowDefinitionRepository.save(definition);
        domainLogger.operation("发布流程定义 id={} code={}", definition.getId().getValue(), definition.getCode());
        return toResult(definition);
    }

    @Override
    public WorkflowDefinitionResult disable(String id, String operatorId) {
        WorkflowDefinition definition = workflowDefinitionRepository.findById(new WorkflowDefinitionId(id))
                .orElseThrow(() -> new WorkflowDefinitionNotFoundException(id));
        definition.disable();
        definition.setUpdatedBy(operatorId);
        definition = workflowDefinitionRepository.save(definition);
        domainLogger.operation("停用流程定义 id={} code={}", definition.getId().getValue(), definition.getCode());
        return toResult(definition);
    }

    private void ensureCodeUnique(String code, WorkflowDefinitionId id) {
        if (workflowDefinitionRepository.existsByCodeAndIdNot(code, id)) {
            throw new WorkflowDefinitionCodeDuplicateException(code);
        }
    }

    private WorkflowDefinitionResult toResult(WorkflowDefinition definition) {
        return new WorkflowDefinitionResult(definition.getId().getValue(), definition.getCode(), definition.getName(),
                definition.getDescription(), definition.getStatus(), definition.getGraph(), definition.getCreatedAt(),
                definition.getUpdatedAt());
    }

}