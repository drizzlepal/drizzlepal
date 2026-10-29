package com.drizzlepal.domains.auth.application.service;

import com.drizzlepal.domains.common.application.service.ApplicationService;
import com.drizzlepal.domains.auth.application.dto.EffectiveSettingAppDto;
import com.drizzlepal.domains.auth.application.dto.EffectiveSettingsAppDto;
import com.drizzlepal.domains.auth.application.dto.SettingAppDto;

/** 设置值服务接口（用户级 + 生效设置）。 */
public interface SettingValueAppService extends ApplicationService {

    /** 获取用户设置值。 */
    SettingAppDto getUserSetting(String code, String userId);

    /** 更新用户设置值。 */
    SettingAppDto updateUserSetting(String code, String valueJson, String userId);

    /** 获取生效设置值（系统 + 用户合并）。 */
    EffectiveSettingAppDto getEffectiveSetting(String code, String userId);

    /** 获取所有生效设置。 */
    EffectiveSettingsAppDto getEffectiveSettings(String userId);

    /** 获取系统级设置值。 */
    SettingAppDto getSystemSetting(String code);

    /** 更新系统级设置值。 */
    SettingAppDto updateSystemSetting(String code, String valueJson, String operatorId);

}
