package com.drizzlepal.domains.agentic.application.admin.command;

import com.drizzlepal.domains.common.application.command.AbstractApplicationCommand;

/** 创建会话命令。 */
public class CreateSessionCommand extends AbstractApplicationCommand {

    private final String title;
    private final String providerId;
    private final String model;
    private final String userId;

    /**
     * 构造创建会话命令。
     */
    public CreateSessionCommand(String title, String providerId, String model, String userId) {
        this.title = title;
        this.providerId = providerId;
        this.model = model;
        this.userId = userId;
    }

    public String getTitle() {
        return title;
    }

    public String getProviderId() {
        return providerId;
    }

    public String getModel() {
        return model;
    }

    public String getUserId() {
        return userId;
    }
}