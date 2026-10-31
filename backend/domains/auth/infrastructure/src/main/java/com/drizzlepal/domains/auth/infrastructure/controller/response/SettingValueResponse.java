package com.drizzlepal.domains.auth.infrastructure.controller.response;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

import java.time.LocalDateTime;

import com.drizzlepal.domains.auth.application.dto.SettingAppDto;

/** 设置值响应。 */
public record SettingValueResponse(String key, String scopeType, String scopeId, String valueJson, String createdBy,
        String updatedBy, LocalDateTime createdAt, LocalDateTime updatedAt) implements InfrastructureResponse {

    public static SettingValueResponse from(SettingAppDto result) {
        return new SettingValueResponse(result.code(), null, null, null, result.createdBy(), result.updatedBy(),
                result.createdAt(), result.updatedAt());
    }

}
