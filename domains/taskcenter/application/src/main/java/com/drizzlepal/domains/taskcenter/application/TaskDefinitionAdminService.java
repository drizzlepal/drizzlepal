package com.drizzlepal.domains.taskcenter.application;

import com.drizzlepal.domains.common.application.service.ApplicationService;
import com.drizzlepal.domains.common.domain.structure.PageResult;
import com.drizzlepal.domains.common.domain.structure.Pageable;
import com.drizzlepal.domains.taskcenter.application.command.CreateTaskDefinitionCommand;
import com.drizzlepal.domains.taskcenter.application.command.UpdateTaskDefinitionCommand;
import com.drizzlepal.domains.taskcenter.application.result.TaskDefinitionResult;

/** 任务模板管理服务。 */
public interface TaskDefinitionAdminService extends ApplicationService {

    TaskDefinitionResult create(CreateTaskDefinitionCommand command, String operatorId);

    TaskDefinitionResult update(UpdateTaskDefinitionCommand command, String operatorId);

    TaskDefinitionResult findById(String id);

    PageResult<TaskDefinitionResult> page(Pageable pageable, String keyword, String operatorId);

    void delete(String id, String operatorId);

}
