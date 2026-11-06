package com.drizzlepal.domains.auth.application.dto;

import java.util.List;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

import lombok.AllArgsConstructor;
import lombok.Data;

/** 更新设置项标签命令。 */
@AllArgsConstructor
@Data
public class UpdateSettingTagsAppDto implements ApplicationDto {

    /** 设置项 ID。 */
    String settingId;

    /** 关联标签 ID 列表。 */
    List<String> tagIds;

}
