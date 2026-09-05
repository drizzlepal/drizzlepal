package com.drizzlepal.domains.taskcenter.application.command;

import com.drizzlepal.domains.common.application.command.AbstractApplicationCommand;

/** 触发任务执行命令。 */
public class TriggerTaskExecutionCommand extends AbstractApplicationCommand {

    private final String taskDefinitionCode;
    private final String requestJson;
    private final String triggerSource;

    public TriggerTaskExecutionCommand(String taskDefinitionCode, String requestJson, String triggerSource) {
        this.taskDefinitionCode = taskDefinitionCode;
        this.requestJson = requestJson;
        this.triggerSource = triggerSource;
    }

    public String getTaskDefinitionCode() {
        return taskDefinitionCode;
    }

    public String getRequestJson() {
        return requestJson;
    }

    public String getTriggerSource() {
        return triggerSource;
    }

}
