package com.drizzlepal.domains.resume.infrastructure.controller.request;

import com.drizzlepal.domains.common.infrastructure.controller.request.InfrastructureRequest;

import jakarta.validation.constraints.NotBlank;

/** 创建/更新简历模板请求（create 与 update 字段一致）。 */
public class TemplateInfraRequest implements InfrastructureRequest {

    /**
     * 模板名称。
     */
    @NotBlank
    private String name;

    /**
     * 模板描述。
     */
    private String description;

    /**
     * 布局 JSON 字符串。
     */
    @NotBlank
    private String layout;

    /** 获取模板名称。 */
    public String getName() {
        return name;
    }

    /** 设置模板名称。 */
    public void setName(String name) {
        this.name = name;
    }

    /** 获取模板描述。 */
    public String getDescription() {
        return description;
    }

    /** 设置模板描述。 */
    public void setDescription(String description) {
        this.description = description;
    }

    /** 获取布局 JSON 字符串。 */
    public String getLayout() {
        return layout;
    }

    /** 设置布局 JSON 字符串。 */
    public void setLayout(String layout) {
        this.layout = layout;
    }

}
