package com.drizzlepal.domains.workflow.infrastructure.persistence.repository;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.common.domain.structure.Pageable;
import com.drizzlepal.domains.common.infrastructure.exception.RepositoryException;
import com.drizzlepal.domains.common.infrastructure.persistence.repository.BaseMybatisPlusRepository;
import com.drizzlepal.domains.workflow.domain.model.aggregate.WorkflowInstance;
import com.drizzlepal.domains.workflow.domain.model.enums.WorkflowInstanceStatus;
import com.drizzlepal.domains.workflow.domain.port.WorkflowInstanceRepository;
import com.drizzlepal.domains.workflow.infrastructure.persistence.assembler.WorkflowInstanceAssembler;
import com.drizzlepal.domains.workflow.infrastructure.persistence.dataobject.WorkflowInstanceDO;
import com.drizzlepal.domains.workflow.infrastructure.persistence.mapper.WorkflowInstanceMapper;

import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * 工作流实例仓储实现。
 */
@Repository
public class WorkflowInstanceRepositoryImpl
        extends
            BaseMybatisPlusRepository<WorkflowInstanceMapper, WorkflowInstanceDO>
        implements
            WorkflowInstanceRepository {

    private final TokenContextProvider tokenContextProvider;

    public WorkflowInstanceRepositoryImpl(WorkflowInstanceMapper mapper, TokenContextProvider tokenContextProvider) {
        super(mapper);
        this.tokenContextProvider = tokenContextProvider;
    }

    @Override
    public WorkflowInstance save(WorkflowInstance instance) {
        var doObj = WorkflowInstanceAssembler.toDO(instance);
        LocalDateTime now = LocalDateTime.now();
        if (instance.getVersion() == 0) {
            doObj.setDeleted(Boolean.FALSE);
            doObj.setCreatedAt(now);
            doObj.setUpdatedAt(now);
            doObj.setCreatedBy(currentUserId());
            doObj.setUpdatedBy(currentUserId());
            doObj.setVersion(1);
            mapper.insert(doObj);
            instance.setVersion(1);
            return instance;
        }
        doObj.setUpdatedAt(now);
        doObj.setUpdatedBy(currentUserId());
        int nextVersion = instance.getVersion() + 1;
        doObj.setVersion(nextVersion);
        int updated = mapper.update(doObj,
                new LambdaUpdateWrapper<WorkflowInstanceDO>().eq(WorkflowInstanceDO::getId, instance.getId())
                        .eq(WorkflowInstanceDO::getVersion, instance.getVersion()));
        if (updated == 0) {
            throw new RepositoryException("实例已被修改，请刷新后重试: " + instance.getId());
        }
        instance.setVersion(nextVersion);
        return instance;
    }

    @Override
    public Optional<WorkflowInstance> findById(String id) {
        return Optional.ofNullable(mapper.selectById(id)).map(WorkflowInstanceAssembler::toDomain);
    }

    @Override
    public PageResult<WorkflowInstance> page(Pageable pageable, String code, String operatorId,
            WorkflowInstanceStatus status) {
        var records = mapper.selectPage(pageable.getPage(), pageable.getSize(), pageable.getOffset(), code, operatorId,
                status == null ? null : status.name());
        long total = mapper.selectPageCount(code, operatorId, status == null ? null : status.name());
        return new PageResult<>(records.stream().map(WorkflowInstanceAssembler::toDomain).collect(Collectors.toList()),
                total, pageable.getPage(), pageable.getSize());
    }

    @Override
    public List<WorkflowInstance> findActiveByDefinitionId(String workflowDefinitionId) {
        return mapper.selectActiveByDefinitionId(workflowDefinitionId).stream().map(WorkflowInstanceAssembler::toDomain)
                .collect(Collectors.toList());
    }

    private String currentUserId() {
        return tokenContextProvider.getUserId().orElse(null);
    }
}