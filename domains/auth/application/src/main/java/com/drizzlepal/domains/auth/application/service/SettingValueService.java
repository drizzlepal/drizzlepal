package com.drizzlepal.domains.auth.application.service;

import com.drizzlepal.domains.common.application.service.ApplicationService;

import com.drizzlepal.domains.auth.application.service.result.EffectiveSettingResult;
import com.drizzlepal.domains.auth.application.service.result.EffectiveSettingsResult;
import com.drizzlepal.domains.auth.application.service.result.SettingResult;

/** 设置值服务接口（用户级 + 生效设置）。 */
public interface SettingValueService extends ApplicationService {

    /** 获取用户设置值。 */
    SettingResult getUserSetting(String code, String userId);

    /** 更新用户设置值。 */
    SettingResult updateUserSetting(String code, String valueJson, String userId);

    /** 获取生效设置值（系统 + 用户合并）。 */
    EffectiveSettingResult getEffectiveSetting(String code, String userId);

    /** 获取所有生效设置。 */
    EffectiveSettingsResult getEffectiveSettings(String userId);

    /** 获取系统级设置值。 */
    SettingResult getSystemSetting(String code);

    /** 更新系统级设置值。 */
    SettingResult updateSystemSetting(String code, String valueJson, String operatorId);

}
