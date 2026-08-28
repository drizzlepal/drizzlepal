package com.drizzlepal.domains.auth.application.admin;

import com.drizzlepal.domains.common.application.service.ApplicationService;

import com.drizzlepal.domains.auth.application.service.command.UpdateSettingCommand;
import com.drizzlepal.domains.auth.application.service.result.SettingResult;

public interface SystemSettingAdminService extends ApplicationService {

    SettingResult getSystemSetting(String key, String operatorId);

    SettingResult updateSystemSetting(UpdateSettingCommand command, String operatorId);

}
