package com.drizzlepal.domains.taskcenter.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 任务编码重复。 */
public class TaskDefinitionCodeDuplicateException extends DomainException {

    public TaskDefinitionCodeDuplicateException(String code) {
        super("任务编码已存在: " + code);
    }

}
