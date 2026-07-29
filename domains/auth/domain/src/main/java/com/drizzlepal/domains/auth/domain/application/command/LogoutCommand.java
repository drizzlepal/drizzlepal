package com.drizzlepal.domains.auth.domain.application.command;

public class LogoutCommand {

    private final String sessionId;

    public LogoutCommand(String sessionId) {
        this.sessionId = sessionId;
    }

    public String getSessionId() {
        return sessionId;
    }

}
