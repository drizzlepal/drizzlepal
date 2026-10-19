package com.drizzlepal.domains.workflow.domain.exception;

import com.drizzlepal.domains.common.domain.exception.DomainException;

/** 流程编码重复。 */
public class WorkflowDefinitionCodeDuplicateException extends DomainException {

    public WorkflowDefinitionCodeDuplicateException(String code) {
        super("流程编码已存在: " + code);
    }

}