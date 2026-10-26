package com.drizzlepal.domains.auth.api.command;

import com.drizzlepal.domains.common.api.command.ApiCommand;

public class ApiGetAuthenticationInfoCommand implements ApiCommand {

    private static final long serialVersionUID = 1L;

    private final String accessToken;

    public ApiGetAuthenticationInfoCommand(String accessToken) {
        this.accessToken = accessToken;
    }

    public String getAccessToken() {
        return accessToken;
    }

}
