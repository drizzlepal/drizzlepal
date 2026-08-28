package com.drizzlepal.domains.auth.application.service.command;

import com.drizzlepal.domains.common.application.command.AbstractApplicationCommand;

public class LogoutCommand extends AbstractApplicationCommand {

    private final String sessionId;

    public LogoutCommand(String sessionId) {
        this.sessionId = sessionId;
    }

    public String getSessionId() {
        return sessionId;
    }

}
