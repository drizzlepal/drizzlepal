package com.drizzlepal.domains.auth.application.service.result;

import java.util.Map;

/** 所有生效设置结果。 */
public record EffectiveSettingsResult(Map<String, String> settings) { }
