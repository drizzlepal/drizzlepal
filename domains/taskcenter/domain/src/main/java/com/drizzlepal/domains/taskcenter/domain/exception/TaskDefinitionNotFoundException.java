package com.drizzlepal.domains.taskcenter.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 任务模板不存在。 */
public class TaskDefinitionNotFoundException extends DomainException {

    public TaskDefinitionNotFoundException(String id) {
        super("任务模板不存在: " + id);
    }

}
