package com.drizzlepal.domains.resume.application.dto;

import com.drizzlepal.domains.common.application.dto.ApplicationDto;

/** 更新自定义简历模板命令。 */
public class UpdateTemplateAppDto implements ApplicationDto {

    /** 模板 ID。 */
    private final String id;

    /** 模板名称。 */
    private final String name;

    /** 模板描述。 */
    private final String description;

    /** 布局 JSON 字符串。 */
    private final String layout;

    /**
     * 构造更新模板命令。
     *
     * @param id
     *        模板 ID
     * @param name
     *        模板名称
     * @param description
     *        模板描述
     * @param layout
     *        布局 JSON 字符串
     */
    public UpdateTemplateAppDto(String id, String name, String description, String layout) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.layout = layout;
    }

    /** 获取模板 ID。 */
    public String getId() {
        return id;
    }

    /** 获取模板名称。 */
    public String getName() {
        return name;
    }

    /** 获取模板描述。 */
    public String getDescription() {
        return description;
    }

    /** 获取布局 JSON 字符串。 */
    public String getLayout() {
        return layout;
    }

}
