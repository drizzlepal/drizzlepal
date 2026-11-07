package com.drizzlepal.domains.auth.application.dto;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

public class RefreshAccessTokenAppDto implements ApplicationDto {

    /**
     * 刷新令牌
     */
    private final String refreshToken;

    public RefreshAccessTokenAppDto(String refreshToken) {
        this.refreshToken = refreshToken;
    }

    public String getRefreshToken() {
        return refreshToken;
    }

}
