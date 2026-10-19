package com.drizzlepal.domains.auth.application.service.command;

import com.drizzlepal.domains.common.application.command.AbstractApplicationCommand;

public class RefreshAccessTokenCommand extends AbstractApplicationCommand {

    private final String refreshToken;

    public RefreshAccessTokenCommand(String refreshToken) {
        this.refreshToken = refreshToken;
    }

    public String getRefreshToken() {
        return refreshToken;
    }

}
