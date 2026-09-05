package com.drizzlepal.domains.taskcenter.domain.repository;

import java.util.List;

import com.drizzlepal.domains.common.domain.repository.DomainRepository;
import com.drizzlepal.domains.taskcenter.domain.model.aggregate.TaskLog;
import com.drizzlepal.domains.taskcenter.domain.model.valueobject.TaskExecutionId;

public interface TaskLogRepository extends DomainRepository {

    TaskLog save(TaskLog taskLog);

    List<TaskLog> findByExecutionId(TaskExecutionId executionId);

}
