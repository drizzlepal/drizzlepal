package com.drizzlepal.domains.auth.application.dto;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

public class GetAuthenticationInfoCommand implements ApplicationDto {

    private final String accessToken;

    public GetAuthenticationInfoCommand(String accessToken) {
        this.accessToken = accessToken;
    }

    public String getAccessToken() {
        return accessToken;
    }

}
