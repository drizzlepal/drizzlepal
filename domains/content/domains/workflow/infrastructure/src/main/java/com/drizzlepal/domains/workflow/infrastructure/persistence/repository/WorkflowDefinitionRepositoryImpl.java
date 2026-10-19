package com.drizzlepal.domains.workflow.infrastructure.persistence.repository;

import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.common.domain.structure.Pageable;
import com.drizzlepal.domains.common.infrastructure.persistence.repository.BaseMybatisPlusRepository;
import com.drizzlepal.domains.workflow.domain.model.aggregate.WorkflowDefinition;
import com.drizzlepal.domains.workflow.domain.model.enums.WorkflowDefinitionStatus;
import com.drizzlepal.domains.workflow.domain.model.valueobject.WorkflowDefinitionId;
import com.drizzlepal.domains.workflow.domain.repository.WorkflowDefinitionRepository;
import com.drizzlepal.domains.workflow.infrastructure.persistence.assembler.WorkflowAssembler;
import com.drizzlepal.domains.workflow.infrastructure.persistence.dataobject.WorkflowDefinitionDO;
import com.drizzlepal.domains.workflow.infrastructure.persistence.mapper.WorkflowDefinitionMapper;

/** 流程定义仓储实现。 */
@Repository
public class WorkflowDefinitionRepositoryImpl
        extends
            BaseMybatisPlusRepository<WorkflowDefinitionMapper, WorkflowDefinitionDO>
        implements
            WorkflowDefinitionRepository {

    private final WorkflowAssembler assembler;

    private final TokenContextProvider tokenContextProvider;

    /**
     * 构造流程定义仓储实现。
     *
     * @param mapper
     *        流程定义 Mapper
     * @param assembler
     *        工作流装配器
     * @param tokenContextProvider
     *        令牌上下文提供者
     */
    public WorkflowDefinitionRepositoryImpl(WorkflowDefinitionMapper mapper, WorkflowAssembler assembler,
            TokenContextProvider tokenContextProvider) {
        super(mapper);
        this.assembler = assembler;
        this.tokenContextProvider = tokenContextProvider;
    }

    @Override
    public WorkflowDefinition save(WorkflowDefinition workflowDefinition) {
        WorkflowDefinitionDO dataObject = assembler.toDataObject(workflowDefinition);
        saveOrUpdate(dataObject);
        workflowDefinition.setCreatedBy(dataObject.getCreatedBy());
        workflowDefinition.setUpdatedBy(dataObject.getUpdatedBy());
        workflowDefinition.setCreatedAt(dataObject.getCreatedAt());
        workflowDefinition.setUpdatedAt(dataObject.getUpdatedAt());
        return workflowDefinition;
    }

    @Override
    public Optional<WorkflowDefinition> findById(WorkflowDefinitionId id) {
        return findActiveById(id.getValue()).map(assembler::toDomain);
    }

    @Override
    public Optional<WorkflowDefinition> findByCode(String code) {
        QueryWrapper<WorkflowDefinitionDO> wrapper = new QueryWrapper<>();
        wrapper.eq("code", code).eq("deleted", Boolean.FALSE);
        return Optional.ofNullable(mapper.selectOne(wrapper)).map(assembler::toDomain);
    }

    @Override
    public PageResult<WorkflowDefinition> page(Pageable pageable, String keyword, WorkflowDefinitionStatus status) {
        Page<WorkflowDefinitionDO> page = new Page<>(pageable.getPage(), pageable.getSize());
        LambdaQueryWrapper<WorkflowDefinitionDO> wrapper = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) {
            wrapper.like(WorkflowDefinitionDO::getCode, keyword).or().like(WorkflowDefinitionDO::getName, keyword);
        }
        if (status != null) {
            wrapper.eq(WorkflowDefinitionDO::getStatus, status.name());
        }
        wrapper.eq(WorkflowDefinitionDO::getDeleted, Boolean.FALSE).orderByDesc(WorkflowDefinitionDO::getCreatedAt);
        Page<WorkflowDefinitionDO> result = mapper.selectPage(page, wrapper);
        return new PageResult<>(result.getRecords().stream().map(assembler::toDomain).toList(), result.getTotal(),
                pageable.getPage(), pageable.getSize());
    }

    @Override
    public boolean existsByCodeAndIdNot(String code, WorkflowDefinitionId id) {
        LambdaQueryWrapper<WorkflowDefinitionDO> wrapper = new LambdaQueryWrapper<WorkflowDefinitionDO>()
                .eq(WorkflowDefinitionDO::getCode, code).eq(WorkflowDefinitionDO::getDeleted, Boolean.FALSE);
        if (id != null) {
            wrapper.ne(WorkflowDefinitionDO::getId, id.getValue());
        }
        return mapper.selectCount(wrapper) > 0;
    }

    @Override
    public void deleteById(WorkflowDefinitionId id) {
        findById(id).ifPresent(workflowDefinition -> {
            workflowDefinition.markDeleted(tokenContextProvider.getUserId().orElse(null));
            WorkflowDefinitionDO dataObject = new WorkflowDefinitionDO();
            dataObject.setId(workflowDefinition.getId().getValue());
            dataObject.setDeletedBy(workflowDefinition.getDeletedBy());
            dataObject.setDeletedAt(workflowDefinition.getDeletedAt());
            softDeleteById(dataObject);
        });
    }

    @Override
    protected void beforeCreate(WorkflowDefinitionDO current, LocalDateTime now) {
        String operatorId = tokenContextProvider.getUserId().orElse(null);
        current.setCreatedBy(operatorId);
        current.setUpdatedBy(operatorId);
    }

    @Override
    protected void beforeUpdate(WorkflowDefinitionDO existed, WorkflowDefinitionDO current, LocalDateTime now) {
        current.setCreatedBy(existed.getCreatedBy());
        current.setUpdatedBy(tokenContextProvider.getUserId().orElse(null));
        current.setDeletedBy(existed.getDeletedBy());
        current.setDeletedAt(existed.getDeletedAt());
    }

}