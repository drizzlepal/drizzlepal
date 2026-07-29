package com.drizzlepal.domains.auth.domain.application.command;

public class RefreshAccessTokenCommand {

    private final String refreshToken;

    public RefreshAccessTokenCommand(String refreshToken) {
        this.refreshToken = refreshToken;
    }

    public String getRefreshToken() {
        return refreshToken;
    }

}
