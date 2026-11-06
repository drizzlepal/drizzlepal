package com.drizzlepal.domains.auth.infrastructure.controller.response;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Data;

/** 生效设置响应。 */
@Data
@AllArgsConstructor
public class EffectiveSettingResponse implements InfrastructureResponse {

    /**
     * 设置项键名。
     */
    String key;

    /**
     * 设置项值 JSON 字符串。
     */
    String valueJson;

    /**
     * 创建时间。
     */
    LocalDateTime createdAt;

    /**
     * 更新时间。
     */
    LocalDateTime updatedAt;

}
