package com.drizzlepal.domains.taskcenter.domain.repository;

import java.util.Optional;

import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.common.domain.structure.Pageable;
import com.drizzlepal.domains.taskcenter.domain.model.aggregate.TaskDefinition;
import com.drizzlepal.domains.taskcenter.domain.model.enums.TaskType;
import com.drizzlepal.domains.taskcenter.domain.model.valueobject.TaskDefinitionId;

public interface TaskDefinitionRepository extends DomainRepository {

    TaskDefinition save(TaskDefinition taskDefinition);

    Optional<TaskDefinition> findById(TaskDefinitionId id);

    Optional<TaskDefinition> findByCode(String code);

    PageResult<TaskDefinition> page(Pageable pageable, String keyword, TaskType taskType, Boolean enabled);

    boolean existsByCodeAndIdNot(String code, TaskDefinitionId id);

    void deleteById(TaskDefinitionId id);

}
