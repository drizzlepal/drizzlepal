package com.drizzlepal.domains.auth.application.dto;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

public class GetAuthenticationInfoAppDto implements ApplicationDto {

    private final String accessToken;

    public GetAuthenticationInfoAppDto(String accessToken) {
        this.accessToken = accessToken;
    }

    public String getAccessToken() {
        return accessToken;
    }

}
