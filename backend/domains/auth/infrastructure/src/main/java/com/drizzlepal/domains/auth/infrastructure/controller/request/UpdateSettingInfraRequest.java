package com.drizzlepal.domains.auth.infrastructure.controller.request;

import com.drizzlepal.domains.common.infrastructure.controller.request.InfrastructureRequest;

import com.drizzlepal.domains.auth.domain.model.enums.SettingTypeDomainEnum;

/** 更新设置项请求。 */
public record UpdateSettingInfraRequest(String name, String description, SettingTypeDomainEnum settingType,
        String options, String placeholder, boolean required, int sort) implements InfrastructureRequest {
    // 纯数据载体，无额外行为
}
