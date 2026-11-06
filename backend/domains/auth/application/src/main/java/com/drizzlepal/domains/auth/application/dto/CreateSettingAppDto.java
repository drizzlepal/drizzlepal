package com.drizzlepal.domains.auth.application.dto;

import com.drizzlepal.domains.auth.domain.model.enums.SettingTypeDomainEnum;
import com.drizzlepal.domains.common.application.dto.ApplicationDto;

import lombok.AllArgsConstructor;
import lombok.Data;

/** 创建设置项命令。 */
@AllArgsConstructor
@Data
public class CreateSettingAppDto implements ApplicationDto {

    /** 设置项编码，唯一标识。 */
    String code;

    /** 设置项名称。 */
    String name;

    /** 设置项描述。 */
    String description;

    /** 设置类型。 */
    SettingTypeDomainEnum settingType;

    /** 选项值，JSON 或枚举可选值。 */
    String options;

    /** 占位符或提示文本。 */
    String placeholder;

    /** 是否必填。 */
    boolean required;

    /** 排序序号。 */
    int sort;

}
