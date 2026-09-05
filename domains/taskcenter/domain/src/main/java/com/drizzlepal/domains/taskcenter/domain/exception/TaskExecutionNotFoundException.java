package com.drizzlepal.domains.taskcenter.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 任务执行不存在。 */
public class TaskExecutionNotFoundException extends DomainException {

    public TaskExecutionNotFoundException(String id) {
        super("任务执行不存在: " + id);
    }

}
