package com.drizzlepal.domains.auth.application.service.command;

import com.drizzlepal.domains.common.application.command.AbstractApplicationCommand;

public class UpdateSettingCommand extends AbstractApplicationCommand {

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
