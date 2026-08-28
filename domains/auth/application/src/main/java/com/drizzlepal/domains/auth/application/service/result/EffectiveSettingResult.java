package com.drizzlepal.domains.auth.application.service.result;

import com.drizzlepal.domains.common.application.result.AbstractApplicationResult;

public class EffectiveSettingResult extends AbstractApplicationResult {

    private final String key;

    private final String valueJson;

    public EffectiveSettingResult(String key, String valueJson) {
        this.key = key;
        this.valueJson = valueJson;
    }

    public String getKey() {
        return key;
    }

    public String getValueJson() {
        return valueJson;
    }

}
