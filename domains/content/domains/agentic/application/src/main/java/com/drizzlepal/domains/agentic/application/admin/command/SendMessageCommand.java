package com.drizzlepal.domains.agentic.application.admin.command;

import com.drizzlepal.domains.common.application.command.AbstractApplicationCommand;

/** 发送消息命令。 */
public class SendMessageCommand extends AbstractApplicationCommand {

    private final String sessionId;
    private final String providerId;
    private final String model;
    private final String content;
    private final String userId;

    /**
     * 构造发送消息命令。
     */
    public SendMessageCommand(String sessionId, String providerId, String model, String content, String userId) {
        this.sessionId = sessionId;
        this.providerId = providerId;
        this.model = model;
        this.content = content;
        this.userId = userId;
    }

    public String getSessionId() {
        return sessionId;
    }

    public String getProviderId() {
        return providerId;
    }

    public String getModel() {
        return model;
    }

    public String getContent() {
        return content;
    }

    public String getUserId() {
        return userId;
    }
}