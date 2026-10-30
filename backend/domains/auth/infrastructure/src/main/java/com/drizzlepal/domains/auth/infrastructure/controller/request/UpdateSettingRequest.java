package com.drizzlepal.domains.auth.infrastructure.controller.request;

import com.drizzlepal.domains.auth.domain.model.enums.SettingTypeDomainEnum;

/** 更新设置项请求。 */
public record UpdateSettingRequest(String name, String description, SettingTypeDomainEnum settingType, String options,
        String placeholder, boolean required, int sort) {
    // 纯数据载体，无额外行为
}
