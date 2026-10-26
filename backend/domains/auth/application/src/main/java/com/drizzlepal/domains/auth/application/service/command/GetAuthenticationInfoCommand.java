package com.drizzlepal.domains.auth.application.service.command;

import com.drizzlepal.domains.common.application.command.ApplicationCommand;

public class GetAuthenticationInfoCommand implements ApplicationCommand {

    private final String accessToken;

    public GetAuthenticationInfoCommand(String accessToken) {
        this.accessToken = accessToken;
    }

    public String getAccessToken() {
        return accessToken;
    }

}
