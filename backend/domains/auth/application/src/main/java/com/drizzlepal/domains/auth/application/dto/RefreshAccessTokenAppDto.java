package com.drizzlepal.domains.auth.application.dto;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

public class RefreshAccessTokenAppDto implements ApplicationDto {

    private final String refreshToken;

    public RefreshAccessTokenAppDto(String refreshToken) {
        this.refreshToken = refreshToken;
    }

    public String getRefreshToken() {
        return refreshToken;
    }

}
