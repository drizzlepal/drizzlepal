package com.drizzlepal.domains.auth.infrastructure.controller.request;

import com.drizzlepal.domains.auth.domain.model.enums.SettingTypeDomainEnum;
import com.drizzlepal.domains.common.infrastructure.controller.request.InfrastructureRequest;

import lombok.AllArgsConstructor;
import lombok.Data;

/** 创建设置项请求。 */
@Data
@AllArgsConstructor
public class CreateSettingInfraRequest implements InfrastructureRequest {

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

}
