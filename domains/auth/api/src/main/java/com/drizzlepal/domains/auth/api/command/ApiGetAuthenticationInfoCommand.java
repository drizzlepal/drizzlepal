package com.drizzlepal.domains.auth.api.command;

public class ApiGetAuthenticationInfoCommand {

    private final String accessToken;

    public ApiGetAuthenticationInfoCommand(String accessToken) {
        this.accessToken = accessToken;
    }

    public String getAccessToken() {
        return accessToken;
    }

}
