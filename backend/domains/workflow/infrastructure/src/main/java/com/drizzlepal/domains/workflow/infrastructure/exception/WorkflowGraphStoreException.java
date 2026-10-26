package com.drizzlepal.domains.workflow.infrastructure.exception;

import com.drizzlepal.domains.common.domain.exception.InfrastructureException;

/** 流程图形编排信息 JSON 落库/回读失败。 */
public class WorkflowGraphStoreException extends InfrastructureException {

    public WorkflowGraphStoreException(String message) {
        super(message);
    }

}