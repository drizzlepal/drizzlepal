package com.drizzlepal.domains.auth.infrastructure.controller.response;

import com.drizzlepal.domains.auth.application.dto.SettingAppDto;
import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Data;

/** 设置值响应。 */
@Data
@AllArgsConstructor
public class SettingValueResponse implements InfrastructureResponse {

    /**
     * 设置项键名。
     */
    String key;

    /**
     * 作用域类型。
     */
    String scopeType;

    /**
     * 作用域 ID。
     */
    String scopeId;

    /**
     * 设置项值 JSON 字符串。
     */
    String valueJson;

    /**
     * 创建人。
     */
    String createdBy;

    /**
     * 更新人。
     */
    String updatedBy;

    /**
     * 创建时间。
     */
    LocalDateTime createdAt;

    /**
     * 更新时间。
     */
    LocalDateTime updatedAt;

    /** 转换构造实例。 */
    public static SettingValueResponse from(SettingAppDto result) {
        return new SettingValueResponse(result.getCode(), null, null, null, result.getCreatedBy(),
                result.getUpdatedBy(), result.getCreatedAt(), result.getUpdatedAt());
    }

}
