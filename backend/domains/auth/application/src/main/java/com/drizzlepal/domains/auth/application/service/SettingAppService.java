package com.drizzlepal.domains.auth.application.service;

import java.util.List;

import com.drizzlepal.domains.auth.application.dto.CreateSettingAppDto;
import com.drizzlepal.domains.auth.application.dto.SettingAppDto;
import com.drizzlepal.domains.auth.application.dto.UpdateSettingAppDto;
import com.drizzlepal.domains.auth.application.dto.UpdateSettingTagsAppDto;
import com.drizzlepal.domains.common.application.service.ApplicationService;

/** 设置项管理服务接口。 */
public interface SettingAppService extends ApplicationService {

    /** 创建设置项。 */
    SettingAppDto create(CreateSettingAppDto command, String operatorId);

    /** 更新设置项。 */
    SettingAppDto update(UpdateSettingAppDto command, String operatorId);

    /** 删除设置项。 */
    void delete(String id, String operatorId);

    /** 根据 ID 查询设置项。 */
    SettingAppDto findById(String id, String operatorId);

    /** 根据编码查询设置项。 */
    SettingAppDto findByCode(String code, String operatorId);

    /** 查询所有设置项。 */
    List<SettingAppDto> findAll(String operatorId);

    /** 根据标签 ID 查询设置项。 */
    List<SettingAppDto> findByTagId(String tagId, String operatorId);

    /** 更新设置项标签。 */
    void updateTags(UpdateSettingTagsAppDto command, String operatorId);

    /** 获取设置项的标签 ID 列表。 */
    List<String> getTagIds(String settingId, String operatorId);

}
