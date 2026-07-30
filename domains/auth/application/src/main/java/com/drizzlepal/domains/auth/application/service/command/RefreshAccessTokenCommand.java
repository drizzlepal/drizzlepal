package com.drizzlepal.domains.auth.application.service.command;

public class RefreshAccessTokenCommand {

    private final String refreshToken;

    public RefreshAccessTokenCommand(String refreshToken) {
        this.refreshToken = refreshToken;
    }

    public String getRefreshToken() {
        return refreshToken;
    }

}
