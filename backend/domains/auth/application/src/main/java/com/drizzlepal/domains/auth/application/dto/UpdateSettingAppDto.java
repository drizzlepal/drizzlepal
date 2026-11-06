package com.drizzlepal.domains.auth.application.dto;

import com.drizzlepal.domains.auth.domain.model.enums.SettingTypeDomainEnum;
import com.drizzlepal.domains.common.application.dto.ApplicationDto;

import lombok.AllArgsConstructor;
import lombok.Data;

/** 更新设置项命令。 */
@AllArgsConstructor
@Data
public class UpdateSettingAppDto implements ApplicationDto {

    /** 设置项主键 ID。 */
    String id;

    /** 设置项名称。 */
    String name;

    /** 设置项描述。 */
    String description;

    /** 设置类型。 */
    SettingTypeDomainEnum settingType;

    /** 选项值。 */
    String options;

    /** 占位符或提示文本。 */
    String placeholder;

    /** 是否必填。 */
    boolean required;

    /** 排序序号。 */
    int sort;

}
