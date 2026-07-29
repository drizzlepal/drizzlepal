package com.drizzlepal.domains.auth.domain.application.command;

public class LogoutAllCommand {

    private final String userId;

    public LogoutAllCommand(String userId) {
        this.userId = userId;
    }

    public String getUserId() {
        return userId;
    }

}
