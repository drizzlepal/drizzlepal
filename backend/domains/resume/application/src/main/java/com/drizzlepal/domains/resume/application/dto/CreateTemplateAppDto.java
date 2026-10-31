package com.drizzlepal.domains.resume.application.dto;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

/** 创建自定义简历模板命令。 */
public class CreateTemplateAppDto implements ApplicationDto {

    private final String name;

    private final String description;

    private final String layout;

    /**
     * 构造创建模板命令。
     *
     * @param name
     *        模板名称
     * @param description
     *        模板描述
     * @param layout
     *        布局 JSON 字符串
     */
    public CreateTemplateAppDto(String name, String description, String layout) {
        this.name = name;
        this.description = description;
        this.layout = layout;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public String getLayout() {
        return layout;
    }

}
