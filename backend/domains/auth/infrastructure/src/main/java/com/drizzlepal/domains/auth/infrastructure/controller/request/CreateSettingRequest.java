package com.drizzlepal.domains.auth.infrastructure.controller.request;

import com.drizzlepal.domains.auth.domain.model.enums.SettingType;

/** 创建设置项请求。 */
public record CreateSettingRequest(String code, String name, String description, SettingType settingType,
        String options, String placeholder, boolean required, int sort) {
    // 纯数据载体，无额外行为
}
