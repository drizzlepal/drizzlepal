package com.drizzlepal.domains.taskcenter.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;
import com.drizzlepal.domains.taskcenter.domain.model.enums.TaskType;

/** 调度器不支持该任务类型。 */
public class UnsupportedTaskTypeException extends DomainException {

    public UnsupportedTaskTypeException(TaskType taskType, String providerName) {
        super("调度器 " + providerName + " 不支持任务类型: " + taskType);
    }

}
