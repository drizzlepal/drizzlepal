package com.drizzlepal.domains.tag.application.admin.command;

import com.drizzlepal.domains.common.application.command.AbstractApplicationCommand;

public class UpdateTagCommand extends AbstractApplicationCommand {

    private final String id;

    private final String name;

    private final String categoryId;

    private final String color;

    private final String description;

    public UpdateTagCommand(String id, String name, String categoryId, String color, String description) {
        this.id = id;
        this.name = name;
        this.categoryId = categoryId;
        this.color = color;
        this.description = description;
    }

    public String getId() {
        return id;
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
