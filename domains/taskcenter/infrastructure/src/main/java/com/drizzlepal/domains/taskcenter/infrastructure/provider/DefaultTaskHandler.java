package com.drizzlepal.domains.taskcenter.infrastructure.provider;

import com.drizzlepal.domains.common.domain.port.DomainLogger;
import com.drizzlepal.domains.taskcenter.application.port.TaskHandler;
import com.drizzlepal.domains.taskcenter.domain.model.aggregate.TaskDefinition;
import com.drizzlepal.domains.taskcenter.domain.model.aggregate.TaskExecution;

/** 默认任务处理器：记录输入并视为成功。 */
public class DefaultTaskHandler implements TaskHandler {

    private final DomainLogger domainLogger;

    public DefaultTaskHandler(DomainLogger domainLogger) {
        this.domainLogger = domainLogger;
    }

    @Override
    public String getName() {
        return "defaultTaskHandler";
    }

    @Override
    public void execute(TaskDefinition taskDefinition, TaskExecution taskExecution) {
        domainLogger.operation("执行任务 handler={} code={} request={}", getName(), taskDefinition.getCode(),
                taskExecution.getRequestJson());
    }

}
