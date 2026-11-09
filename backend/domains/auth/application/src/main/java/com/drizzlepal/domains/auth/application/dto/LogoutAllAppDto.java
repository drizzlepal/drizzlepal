package com.drizzlepal.domains.auth.application.dto;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

public class LogoutAllAppDto implements ApplicationDto {

    /**
     * 用户ID
     */
    private final String userId;

    /** 构造全部登出命令。 */
    public LogoutAllAppDto(String userId) {
        this.userId = userId;
    }

    /** 获取用户ID。 */
    public String getUserId() {
        return userId;
    }

}
