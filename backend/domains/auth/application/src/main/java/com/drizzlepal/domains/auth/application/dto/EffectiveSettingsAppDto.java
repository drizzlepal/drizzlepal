package com.drizzlepal.domains.auth.application.dto;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

import java.util.Map;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * 生效设置响应。
 */
@AllArgsConstructor
@Data
public class EffectiveSettingsAppDto implements ApplicationDto {

    /** 生效设置键值对。 */
    Map<String, String> settings;

}
