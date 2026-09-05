package com.drizzlepal.domains.taskcenter.infrastructure.persistence.repository;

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
import com.drizzlepal.domains.taskcenter.domain.model.aggregate.TaskDefinition;
import com.drizzlepal.domains.taskcenter.domain.model.enums.TaskType;
import com.drizzlepal.domains.taskcenter.domain.model.valueobject.TaskDefinitionId;
import com.drizzlepal.domains.taskcenter.domain.repository.TaskDefinitionRepository;
import com.drizzlepal.domains.taskcenter.infrastructure.persistence.assembler.TaskCenterAssembler;
import com.drizzlepal.domains.taskcenter.infrastructure.persistence.dataobject.TaskDefinitionDO;
import com.drizzlepal.domains.taskcenter.infrastructure.persistence.mapper.TaskDefinitionMapper;

@Repository
public class TaskDefinitionRepositoryImpl extends BaseMybatisPlusRepository<TaskDefinitionMapper, TaskDefinitionDO>
        implements
            TaskDefinitionRepository {

    private final TaskCenterAssembler assembler;
    private final TokenContextProvider tokenContextProvider;

    public TaskDefinitionRepositoryImpl(TaskDefinitionMapper mapper, TaskCenterAssembler assembler,
            TokenContextProvider tokenContextProvider) {
        super(mapper);
        this.assembler = assembler;
        this.tokenContextProvider = tokenContextProvider;
    }

    @Override
    public TaskDefinition save(TaskDefinition taskDefinition) {
        TaskDefinitionDO dataObject = assembler.toDataObject(taskDefinition);
        saveOrUpdate(dataObject);
        taskDefinition.setCreatedBy(dataObject.getCreatedBy());
        taskDefinition.setUpdatedBy(dataObject.getUpdatedBy());
        taskDefinition.setCreatedAt(dataObject.getCreatedAt());
        taskDefinition.setUpdatedAt(dataObject.getUpdatedAt());
        taskDefinition.setProviderTaskId(dataObject.getProviderTaskId());
        return taskDefinition;
    }

    @Override
    public Optional<TaskDefinition> findById(TaskDefinitionId id) {
        return findActiveById(id.getValue()).map(assembler::toDomain);
    }

    @Override
    public Optional<TaskDefinition> findByCode(String code) {
        QueryWrapper<TaskDefinitionDO> wrapper = new QueryWrapper<>();
        wrapper.eq("code", code).eq("deleted", Boolean.FALSE);
        return Optional.ofNullable(mapper.selectOne(wrapper)).map(assembler::toDomain);
    }

    @Override
    public PageResult<TaskDefinition> page(Pageable pageable, String keyword, TaskType taskType, Boolean enabled) {
        Page<TaskDefinitionDO> page = new Page<>(pageable.getPage(), pageable.getSize());
        LambdaQueryWrapper<TaskDefinitionDO> wrapper = new LambdaQueryWrapper<>();
        if (keyword != null && !keyword.isBlank()) {
            wrapper.like(TaskDefinitionDO::getCode, keyword).or().like(TaskDefinitionDO::getName, keyword);
        }
        if (taskType != null) {
            wrapper.eq(TaskDefinitionDO::getTaskType, taskType.name());
        }
        if (enabled != null) {
            wrapper.eq(TaskDefinitionDO::getEnabled, enabled);
        }
        wrapper.eq(TaskDefinitionDO::getDeleted, Boolean.FALSE).orderByDesc(TaskDefinitionDO::getCreatedAt);
        Page<TaskDefinitionDO> result = mapper.selectPage(page, wrapper);
        return new PageResult<>(result.getRecords().stream().map(assembler::toDomain).toList(), result.getTotal(),
                pageable.getPage(), pageable.getSize());
    }

    @Override
    public boolean existsByCodeAndIdNot(String code, TaskDefinitionId id) {
        LambdaQueryWrapper<TaskDefinitionDO> wrapper = new LambdaQueryWrapper<TaskDefinitionDO>()
                .eq(TaskDefinitionDO::getCode, code).eq(TaskDefinitionDO::getDeleted, Boolean.FALSE);
        if (id != null) {
            wrapper.ne(TaskDefinitionDO::getId, id.getValue());
        }
        return mapper.selectCount(wrapper) > 0;
    }

    @Override
    public void deleteById(TaskDefinitionId id) {
        findById(id).ifPresent(taskDefinition -> {
            taskDefinition.markDeleted(tokenContextProvider.getUserId().orElse(null));
            TaskDefinitionDO dataObject = new TaskDefinitionDO();
            dataObject.setId(taskDefinition.getId().getValue());
            dataObject.setDeletedBy(taskDefinition.getDeletedBy());
            dataObject.setDeletedAt(taskDefinition.getDeletedAt());
            softDeleteById(dataObject);
        });
    }

    @Override
    protected void beforeCreate(TaskDefinitionDO current, LocalDateTime now) {
        String operatorId = tokenContextProvider.getUserId().orElse(null);
        current.setCreatedBy(operatorId);
        current.setUpdatedBy(operatorId);
    }

    @Override
    protected void beforeUpdate(TaskDefinitionDO existed, TaskDefinitionDO current, LocalDateTime now) {
        current.setCreatedBy(existed.getCreatedBy());
        current.setUpdatedBy(tokenContextProvider.getUserId().orElse(null));
        current.setDeletedBy(existed.getDeletedBy());
        current.setDeletedAt(existed.getDeletedAt());
    }

}
