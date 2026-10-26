package com.drizzlepal.domains.auth.application.service.command;

import com.drizzlepal.domains.common.application.command.ApplicationCommand;

public class LogoutAllCommand implements ApplicationCommand {

    private final String userId;

    public LogoutAllCommand(String userId) {
        this.userId = userId;
    }

    public String getUserId() {
        return userId;
    }

}
