package com.drizzlepal.domains.auth.application.dto;

import java.util.Map;

/** 所有生效设置结果。 */
public record EffectiveSettingsResult(Map<String, String> settings) {}
