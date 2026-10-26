package com.drizzlepal.domains.auth.application.service.command;

import com.drizzlepal.domains.common.application.command.ApplicationCommand;

public class RefreshAccessTokenCommand implements ApplicationCommand {

    private final String refreshToken;

    public RefreshAccessTokenCommand(String refreshToken) {
        this.refreshToken = refreshToken;
    }

    public String getRefreshToken() {
        return refreshToken;
    }

}
