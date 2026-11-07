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

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getLayout() {
        return layout;
    }

    public void setLayout(String layout) {
        this.layout = layout;
    }

}
