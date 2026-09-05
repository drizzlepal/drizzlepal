package com.drizzlepal.domains.taskcenter.domain.repository;

import java.util.List;
import java.util.Optional;

import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.common.domain.structure.Pageable;
import com.drizzlepal.domains.taskcenter.domain.model.aggregate.TaskExecution;
import com.drizzlepal.domains.taskcenter.domain.model.enums.TaskExecutionStatus;
import com.drizzlepal.domains.taskcenter.domain.model.valueobject.TaskExecutionId;

public interface TaskExecutionRepository extends DomainRepository {

    TaskExecution save(TaskExecution taskExecution);

    Optional<TaskExecution> findById(TaskExecutionId id);

    PageResult<TaskExecution> page(Pageable pageable, String taskDefinitionCode, TaskExecutionStatus status);

    List<TaskExecution> findByTaskDefinitionCode(String taskDefinitionCode);

}
