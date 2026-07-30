package com.drizzlepal.domains.auth.application.service.command;

public class LogoutCommand {

    private final String sessionId;

    public LogoutCommand(String sessionId) {
        this.sessionId = sessionId;
    }

    public String getSessionId() {
        return sessionId;
    }

}
