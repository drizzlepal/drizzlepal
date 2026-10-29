package com.drizzlepal.domains.auth.infrastructure.controller.response;

import java.time.LocalDateTime;

/** 生效设置响应。 */
public record EffectiveSettingResponse(String key, String valueJson, LocalDateTime createdAt, LocalDateTime updatedAt) {
    // 纯数据载体，无额外行为
}
