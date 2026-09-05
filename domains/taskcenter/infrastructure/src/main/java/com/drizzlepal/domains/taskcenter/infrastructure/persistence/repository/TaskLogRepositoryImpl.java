package com.drizzlepal.domains.taskcenter.infrastructure.persistence.repository;

import java.util.List;

import org.springframework.stereotype.Repository;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.drizzlepal.domains.taskcenter.domain.model.aggregate.TaskLog;
import com.drizzlepal.domains.taskcenter.domain.model.valueobject.TaskExecutionId;
import com.drizzlepal.domains.taskcenter.domain.repository.TaskLogRepository;
import com.drizzlepal.domains.taskcenter.infrastructure.persistence.assembler.TaskCenterAssembler;
import com.drizzlepal.domains.taskcenter.infrastructure.persistence.dataobject.TaskLogDO;
import com.drizzlepal.domains.taskcenter.infrastructure.persistence.mapper.TaskLogMapper;

@Repository
public class TaskLogRepositoryImpl implements TaskLogRepository {

    private final TaskLogMapper mapper;
    private final TaskCenterAssembler assembler;

    public TaskLogRepositoryImpl(TaskLogMapper mapper, TaskCenterAssembler assembler) {
        this.mapper = mapper;
        this.assembler = assembler;
    }

    @Override
    public TaskLog save(TaskLog taskLog) {
        TaskLogDO dataObject = assembler.toDataObject(taskLog);
        dataObject.setCreatedAt(taskLog.getCreatedAt());
        mapper.insert(dataObject);
        return taskLog;
    }

    @Override
    public List<TaskLog> findByExecutionId(TaskExecutionId executionId) {
        QueryWrapper<TaskLogDO> wrapper = new QueryWrapper<>();
        wrapper.eq("task_execution_id", executionId.getValue()).orderByAsc("created_at");
        return mapper.selectList(wrapper).stream().map(assembler::toDomain).toList();
    }

}
