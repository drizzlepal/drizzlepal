package com.drizzlepal.domains.auth.application.service.command;

public class UpdateSettingCommand {

    private final String key;

    private final String valueJson;

    public UpdateSettingCommand(String key, String valueJson) {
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
