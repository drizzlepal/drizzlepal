package com.drizzlepal.domains.auth.application.dto;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

import lombok.AllArgsConstructor;
import lombok.Data;

/** 生效设置结果。 */
@AllArgsConstructor
@Data
public class EffectiveSettingAppDto implements ApplicationDto {

    /** 设置项键名。 */
    String key;

    /** 设置值 JSON。 */
    String valueJson;

}
