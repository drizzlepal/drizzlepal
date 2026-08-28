package com.drizzlepal.domains.auth.application.service.result;

import com.drizzlepal.domains.common.application.result.AbstractApplicationResult;

import java.util.Map;

public class EffectiveSettingsResult extends AbstractApplicationResult {

    private final Map<String, String> settings;

    public EffectiveSettingsResult(Map<String, String> settings) {
        this.settings = settings;
    }

    public Map<String, String> getSettings() {
        return settings;
    }

}
