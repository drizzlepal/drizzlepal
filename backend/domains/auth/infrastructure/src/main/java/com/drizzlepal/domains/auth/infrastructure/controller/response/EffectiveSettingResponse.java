package com.drizzlepal.domains.auth.infrastructure.controller.response;

import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

import java.time.LocalDateTime;

/** 生效设置响应。 */
public record EffectiveSettingResponse(String key, String valueJson, LocalDateTime createdAt,
        LocalDateTime updatedAt) implements InfrastructureResponse {
    // 纯数据载体，无额外行为
}
