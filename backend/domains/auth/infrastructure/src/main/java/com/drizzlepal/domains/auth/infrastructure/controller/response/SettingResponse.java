package com.drizzlepal.domains.auth.infrastructure.controller.response;

import com.drizzlepal.domains.auth.application.dto.SettingAppDto;
import com.drizzlepal.domains.auth.domain.model.enums.SettingTypeDomainEnum;
import com.drizzlepal.domains.common.infrastructure.controller.response.InfrastructureResponse;

import java.time.LocalDateTime;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Data;

/** 设置项管理响应。 */
@Data
@AllArgsConstructor
public class SettingResponse implements InfrastructureResponse {

    /**
     * 设置项 ID。
     */
    String id;

    /**
     * 设置项编码。
     */
    String code;

    /**
     * 设置项名称。
     */
    String name;

    /**
     * 设置项描述。
     */
    String description;

    /**
     * 设置项类型。
     */
    SettingTypeDomainEnum settingType;

    /**
     * 设置项选项值。
     */
    String options;

    /**
     * 设置项占位符。
     */
    String placeholder;

    /**
     * 是否必填。
     */
    boolean required;

    /**
     * 排序序号。
     */
    int sort;

    /**
     * 设置项标签 ID 列表。
     */
    List<String> tagIds;

    /**
     * 创建人。
     */
    String createdBy;

    /**
     * 更新人。
     */
    String updatedBy;

    /**
     * 创建时间。
     */
    LocalDateTime createdAt;

    /**
     * 更新时间。
     */
    LocalDateTime updatedAt;

    /**
     * 由应用结果构造响应。
     *
     * @param result
     *        设置项应用结果
     * @return 设置项响应
     */
    public static SettingResponse from(SettingAppDto result) {
        return new SettingResponse(result.getId(), result.getCode(), result.getName(), result.getDescription(),
                result.getSettingType(), result.getOptions(), result.getPlaceholder(), result.isRequired(),
                result.getSort(), result.getTagIds(), result.getCreatedBy(), result.getUpdatedBy(), result.getCreatedAt(),
                result.getUpdatedAt());
    }

}
