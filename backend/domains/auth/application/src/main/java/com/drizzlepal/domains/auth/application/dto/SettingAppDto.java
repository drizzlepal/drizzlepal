package com.drizzlepal.domains.auth.application.dto;

import java.time.LocalDateTime;
import java.util.List;

import com.drizzlepal.domains.auth.domain.model.enums.SettingTypeDomainEnum;
import com.drizzlepal.domains.common.application.dto.ApplicationDto;

import lombok.AllArgsConstructor;
import lombok.Data;

/** 设置值查询结果。 */
@AllArgsConstructor
@Data
public class SettingAppDto implements ApplicationDto {

    /** 设置项主键 ID。 */
    String id;

    /** 设置项编码。 */
    String code;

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

    /** 关联标签 ID 列表。 */
    List<String> tagIds;

    /** 创建人。 */
    String createdBy;

    /** 更新人。 */
    String updatedBy;

    /** 创建时间。 */
    LocalDateTime createdAt;

    /** 更新时间。 */
    LocalDateTime updatedAt;

    /** 设置值 JSON。 */
    String valueJson;

}
