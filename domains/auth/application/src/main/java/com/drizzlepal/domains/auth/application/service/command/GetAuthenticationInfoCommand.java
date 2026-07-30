package com.drizzlepal.domains.auth.application.service.command;

public class GetAuthenticationInfoCommand {

    private final String accessToken;

    public GetAuthenticationInfoCommand(String accessToken) {
        this.accessToken = accessToken;
    }

    public String getAccessToken() {
        return accessToken;
    }

}
