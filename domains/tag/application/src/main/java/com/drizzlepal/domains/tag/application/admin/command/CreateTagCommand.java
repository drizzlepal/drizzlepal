package com.drizzlepal.domains.tag.application.admin.command;

import com.drizzlepal.domains.common.application.command.AbstractApplicationCommand;

public class CreateTagCommand extends AbstractApplicationCommand {

    private final String name;

    private final String categoryId;

    private final String color;

    private final String description;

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
