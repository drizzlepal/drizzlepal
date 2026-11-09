package com.drizzlepal.domains.auth.infrastructure.controller.response;

import com.drizzlepal.domains.auth.application.dto.SettingAppDto;
import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Data;

/** 设置值响应（value 为已解析的 JSON 值）。 */
@Data
@AllArgsConstructor
public class SettingValueDto implements InfrastructureResponse {

    /**
     * 设置项键名。
     */
    String key;

    /**
     * 设置项值（已解析的 JSON 对象）。
     */
    Object value;

    /**
     * 创建时间。
     */
    LocalDateTime createdAt;

    /**
     * 更新时间。
     */
    LocalDateTime updatedAt;

    /** 转换构造实例。 */
    public static SettingValueDto from(SettingAppDto result, Object parsedValue) {
        return new SettingValueDto(result.getCode(), parsedValue, result.getCreatedAt(), result.getUpdatedAt());
    }

}
