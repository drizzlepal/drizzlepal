package com.drizzlepal.domains.auth.application.service.command;

public class LogoutAllCommand {

    private final String userId;

    public LogoutAllCommand(String userId) {
        this.userId = userId;
    }

    public String getUserId() {
        return userId;
    }

}
