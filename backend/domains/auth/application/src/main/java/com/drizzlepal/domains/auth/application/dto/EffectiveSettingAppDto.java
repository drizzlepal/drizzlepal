package com.drizzlepal.domains.auth.application.dto;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

/** 生效设置结果。 */
public record EffectiveSettingAppDto(String key, String valueJson) implements ApplicationDto { }
