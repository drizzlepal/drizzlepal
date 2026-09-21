package com.drizzlepal.domains.tag.application.admin.command;

import com.drizzlepal.domains.common.application.command.AbstractApplicationCommand;

public class CreateTagCommand extends AbstractApplicationCommand {

    private final String name;

    private final String categoryId;

    private final String color;

    private final String description;

    /**
     * 构造创建标签命令。
     *
     * @param name
     *        标签名称
     * @param categoryId
     *        所属类别ID
     * @param color
     *        标签颜色
     * @param description
     *        描述
     */
    public CreateTagCommand(String name, String categoryId, String color, String description) {
        this.name = name;
        this.categoryId = categoryId;
        this.color = color;
        this.description = description;
    }

    public String getName() {
        return name;
    }

    public String getCategoryId() {
        return categoryId;
    }

    public String getColor() {
        return color;
    }

    public String getDescription() {
        return description;
    }

}
