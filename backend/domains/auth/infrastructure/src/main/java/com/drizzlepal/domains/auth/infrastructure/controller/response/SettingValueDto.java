package com.drizzlepal.domains.auth.infrastructure.controller.response;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

import java.time.LocalDateTime;

import com.drizzlepal.domains.auth.application.dto.SettingAppDto;

/** 设置值响应（value 为已解析的 JSON 值）。 */
public record SettingValueDto(String key, Object value, LocalDateTime createdAt,
        LocalDateTime updatedAt) implements InfrastructureResponse {

    public static SettingValueDto from(SettingAppDto result, Object parsedValue) {
        return new SettingValueDto(result.code(), parsedValue, result.createdAt(), result.updatedAt());
    }

}