package com.drizzlepal.domains.auth.application.dto;

import java.util.Map;
import com.drizzlepal.domains.common.application.dto.ApplicationDto;

/** 所有生效设置结果。 */
public record EffectiveSettingsAppDto(Map<String, String> settings)  implements ApplicationDto {}
