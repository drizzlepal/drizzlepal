package com.drizzlepal.domains.auth.application.admin;

import java.util.List;

import com.drizzlepal.domains.auth.application.admin.command.CreateSettingCommand;
import com.drizzlepal.domains.auth.application.admin.command.UpdateSettingCommand;
import com.drizzlepal.domains.auth.application.admin.command.UpdateSettingTagsCommand;
import com.drizzlepal.domains.auth.application.admin.result.SettingResult;

/** 设置项管理服务接口。 */
public interface SettingAdminService {

    /** 创建设置项。 */
    SettingResult create(CreateSettingCommand command, String operatorId);

    /** 更新设置项。 */
    SettingResult update(UpdateSettingCommand command, String operatorId);

    /** 删除设置项。 */
    void delete(String id, String operatorId);

    /** 根据 ID 查询设置项。 */
    SettingResult findById(String id, String operatorId);

    /** 根据编码查询设置项。 */
    SettingResult findByCode(String code, String operatorId);

    /** 查询所有设置项。 */
    List<SettingResult> findAll(String operatorId);

    /** 根据标签 ID 查询设置项。 */
    List<SettingResult> findByTagId(String tagId, String operatorId);

    /** 更新设置项标签。 */
    void updateTags(UpdateSettingTagsCommand command, String operatorId);

    /** 获取设置项的标签 ID 列表。 */
    List<String> getTagIds(String settingId, String operatorId);

}
