package com.drizzlepal.domains.taskcenter.infrastructure.persistence.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.stereotype.Repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.drizzlepal.commons.security.TokenContextProvider;
import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.common.domain.structure.Pageable;
import com.drizzlepal.domains.common.infrastructure.persistence.repository.BaseMybatisPlusRepository;
import com.drizzlepal.domains.taskcenter.domain.model.aggregate.TaskExecution;
import com.drizzlepal.domains.taskcenter.domain.model.enums.TaskExecutionStatus;
import com.drizzlepal.domains.taskcenter.domain.model.valueobject.TaskExecutionId;
import com.drizzlepal.domains.taskcenter.domain.repository.TaskExecutionRepository;
import com.drizzlepal.domains.taskcenter.infrastructure.persistence.assembler.TaskCenterAssembler;
import com.drizzlepal.domains.taskcenter.infrastructure.persistence.dataobject.TaskExecutionDO;
import com.drizzlepal.domains.taskcenter.infrastructure.persistence.mapper.TaskExecutionMapper;

@Repository
public class TaskExecutionRepositoryImpl extends BaseMybatisPlusRepository<TaskExecutionMapper, TaskExecutionDO>
        implements
            TaskExecutionRepository {

    private final TaskCenterAssembler assembler;
    private final TokenContextProvider tokenContextProvider;

    public TaskExecutionRepositoryImpl(TaskExecutionMapper mapper, TaskCenterAssembler assembler,
            TokenContextProvider tokenContextProvider) {
        super(mapper);
        this.assembler = assembler;
        this.tokenContextProvider = tokenContextProvider;
    }

    @Override
    public TaskExecution save(TaskExecution taskExecution) {
        TaskExecutionDO dataObject = assembler.toDataObject(taskExecution);
        saveOrUpdate(dataObject);
        taskExecution.setCreatedBy(dataObject.getCreatedBy());
        taskExecution.setUpdatedBy(dataObject.getUpdatedBy());
        taskExecution.setCreatedAt(dataObject.getCreatedAt());
        taskExecution.setUpdatedAt(dataObject.getUpdatedAt());
        return taskExecution;
    }

    @Override
    public Optional<TaskExecution> findById(TaskExecutionId id) {
        return findActiveById(id.getValue()).map(assembler::toDomain);
    }

    @Override
    public PageResult<TaskExecution> page(Pageable pageable, String taskDefinitionCode, TaskExecutionStatus status) {
        Page<TaskExecutionDO> page = new Page<>(pageable.getPage(), pageable.getSize());
        LambdaQueryWrapper<TaskExecutionDO> wrapper = new LambdaQueryWrapper<>();
        if (taskDefinitionCode != null && !taskDefinitionCode.isBlank()) {
            wrapper.eq(TaskExecutionDO::getTaskDefinitionCode, taskDefinitionCode);
        }
        if (status != null) {
            wrapper.eq(TaskExecutionDO::getStatus, status.name());
        }
        wrapper.eq(TaskExecutionDO::getDeleted, Boolean.FALSE).orderByDesc(TaskExecutionDO::getCreatedAt);
        Page<TaskExecutionDO> result = mapper.selectPage(page, wrapper);
        return new PageResult<>(result.getRecords().stream().map(assembler::toDomain).toList(), result.getTotal(),
                pageable.getPage(), pageable.getSize());
    }

    @Override
    public List<TaskExecution> findByTaskDefinitionCode(String taskDefinitionCode) {
        QueryWrapper<TaskExecutionDO> wrapper = new QueryWrapper<>();
        wrapper.eq("task_definition_code", taskDefinitionCode).eq("deleted", Boolean.FALSE).orderByDesc("created_at");
        return mapper.selectList(wrapper).stream().map(assembler::toDomain).toList();
    }

    @Override
    protected void beforeCreate(TaskExecutionDO current, LocalDateTime now) {
        String operatorId = tokenContextProvider.getUserId().orElse(null);
        current.setCreatedBy(operatorId);
        current.setUpdatedBy(operatorId);
    }

    @Override
    protected void beforeUpdate(TaskExecutionDO existed, TaskExecutionDO current, LocalDateTime now) {
        current.setCreatedBy(existed.getCreatedBy());
        current.setUpdatedBy(tokenContextProvider.getUserId().orElse(null));
        current.setDeletedBy(existed.getDeletedBy());
        current.setDeletedAt(existed.getDeletedAt());
    }

}
