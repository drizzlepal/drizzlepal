package com.drizzlepal.domains.auth.application.dto;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

public class RefreshAccessTokenAppDto implements ApplicationDto {

    /**
     * 刷新令牌
     */
    private final String refreshToken;

    /** 构造刷新访问令牌命令。 */
    public RefreshAccessTokenAppDto(String refreshToken) {
        this.refreshToken = refreshToken;
    }

    /** 获取刷新令牌。 */
    public String getRefreshToken() {
        return refreshToken;
    }

}
