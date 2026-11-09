package com.drizzlepal.domains.auth.application.dto;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

public class GetAuthenticationInfoAppDto implements ApplicationDto {

    /**
     * 访问令牌
     */
    private final String accessToken;

    /** 构造查询认证信息命令。 */
    public GetAuthenticationInfoAppDto(String accessToken) {
        this.accessToken = accessToken;
    }

    /** 获取访问令牌。 */
    public String getAccessToken() {
        return accessToken;
    }

}
