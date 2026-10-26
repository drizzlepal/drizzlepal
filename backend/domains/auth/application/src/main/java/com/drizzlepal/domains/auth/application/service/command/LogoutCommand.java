package com.drizzlepal.domains.auth.application.service.command;

import com.drizzlepal.domains.common.application.command.ApplicationCommand;

public class LogoutCommand implements ApplicationCommand {

    private final String sessionId;

    public LogoutCommand(String sessionId) {
        this.sessionId = sessionId;
    }

    public String getSessionId() {
        return sessionId;
    }

}
