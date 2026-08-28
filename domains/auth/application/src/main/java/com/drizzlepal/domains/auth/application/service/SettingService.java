package com.drizzlepal.domains.auth.application.service;

import com.drizzlepal.domains.common.application.service.ApplicationService;

import com.drizzlepal.domains.auth.application.service.command.UpdateSettingCommand;
import com.drizzlepal.domains.auth.application.service.result.EffectiveSettingResult;
import com.drizzlepal.domains.auth.application.service.result.EffectiveSettingsResult;
import com.drizzlepal.domains.auth.application.service.result.SettingResult;

public interface SettingService extends ApplicationService {

    SettingResult getCurrentUserSetting(String key, String userId);

    SettingResult updateCurrentUserSetting(UpdateSettingCommand command, String userId);

    EffectiveSettingResult getEffectiveSetting(String key, String userId);

    EffectiveSettingsResult getEffectiveSettings(String userId);

}
