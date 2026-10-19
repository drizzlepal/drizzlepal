package com.drizzlepal.domains.resume.application.command;

import com.drizzlepal.domains.common.application.command.AbstractApplicationCommand;

/** 更新自定义简历模板命令。 */
public class UpdateTemplateCommand extends AbstractApplicationCommand {

    private final String id;

    private final String name;

    private final String description;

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
    public UpdateTemplateCommand(String id, String name, String description, String layout) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.layout = layout;
    }

    public String getId() {
        return id;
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
